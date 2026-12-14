package de.westnordost.streetcomplete.data.osm.edits

import de.westnordost.streetcomplete.data.osm.geometry.ElementGeometry
import de.westnordost.streetcomplete.data.osm.mapdata.ElementKey
import de.westnordost.streetcomplete.data.osm.mapdata.MapDataUpdates
import de.westnordost.streetcomplete.util.Listeners
import de.westnordost.streetcomplete.util.ktx.nowAsEpochMilliseconds
import de.westnordost.streetcomplete.util.logs.Log
import kotlinx.atomicfu.locks.ReentrantLock
import kotlinx.atomicfu.locks.withLock

class ElementEditsControllerImpl(
    private val editsDB: ElementEditsDao,
    private val editElementsDB: EditElementsDao,
    private val elementIdProviderDB: ElementIdProviderDao
) : ElementEditsController {

    private val listeners = Listeners<ElementEditsSource.Listener>()

    private val lock = ReentrantLock()

    /* Temporary ids replaced by real ids on upload, for edits added afterward that still refer to
     * the temporary id (e.g. a quest form was open during upload). Temporary ids are never reused. */
    private val replacedElementIds = HashMap<ElementKey, Long>()

    private fun withUpToDateElementIds(edit: ElementEdit): ElementEdit =
        if (edit.action.elementKeys.none { it in replacedElementIds }) edit
        else edit.copy(action = edit.action.idsUpdatesApplied(replacedElementIds))

    /* ----------------------- Unsynced edits and syncing them -------------------------------- */

    override fun add(
        type: ElementEditType,
        geometry: ElementGeometry,
        source: String,
        action: ElementEditAction,
        isNearUserLocation: Boolean
    ) {
        Log.d(TAG, "Add ${type.name} for ${action.elementKeys.joinToString()}")
        add(ElementEdit(0, type, geometry, source, nowAsEpochMilliseconds(), false, action, isNearUserLocation))
    }

    override fun get(id: Long): ElementEdit? =
        editsDB.get(id)

    override fun getAll(): List<ElementEdit> =
        editsDB.getAll()

    override fun getAllUnsynced(): List<ElementEdit> =
        editsDB.getAllUnsynced()

    override fun getOldestUnsynced(): ElementEdit? =
        editsDB.getOldestUnsynced()

    override fun getIdProvider(id: Long): ElementIdProvider =
        elementIdProviderDB.get(id)

    /** Delete old synced (aka uploaded) edits older than the given timestamp. Used to clear
     *  the undo history */
    override fun deleteSyncedOlderThan(timestamp: Long): Int {
        var deletedCount = 0
        var deleteEdits: List<ElementEdit> = listOf()
        lock.withLock {
            deleteEdits = editsDB.getSyncedOlderThan(timestamp)
            if (deleteEdits.isEmpty()) return 0
            val ids = deleteEdits.map { it.id }
            deletedCount = editsDB.deleteAll(ids)
            editElementsDB.deleteAll(ids)
        }
        onDeletedEdits(deleteEdits)
        /* must be deleted after the callback because the callback might want to get the id provider
           for that edit */
        elementIdProviderDB.deleteAll(deleteEdits.map { it.id })
        return deletedCount
    }

    override fun getUnsyncedCount(): Int =
        editsDB.getUnsyncedCount()

    override fun getPositiveUnsyncedCount(): Int {
        val unsynced = editsDB.getAllUnsynced().map { it.action }
        return unsynced.filter { it !is IsRevertAction }.size - unsynced.filter { it is IsRevertAction }.size
    }

    override fun markSynced(edit: ElementEdit, elementUpdates: MapDataUpdates) {
        val idUpdatesMap = elementUpdates.idUpdates.associate {
            ElementKey(it.elementType, it.oldElementId) to it.newElementId
        }
        var syncSuccess = false
        lock.withLock {
            replacedElementIds.putAll(idUpdatesMap)
            val editIdsToUpdate = elementUpdates.idUpdates.flatMapTo(HashSet()) {
                editElementsDB.getAllByElement(it.elementType, it.oldElementId)
            }
            for (id in editIdsToUpdate) {
                val oldEdit = editsDB.get(id) ?: continue
                val updatedEdit = oldEdit.copy(action = oldEdit.action.idsUpdatesApplied(idUpdatesMap))
                editsDB.put(updatedEdit)
                // must clear first because the element ids associated with this id are different now
                editElementsDB.delete(id)
                editElementsDB.put(id, updatedEdit.action.elementKeys)
            }
            syncSuccess = editsDB.markSynced(edit.id)
        }
        if (syncSuccess) onSyncedEdit(edit.copy(isSynced = true))
        elementIdProviderDB.updateIds(elementUpdates.idUpdates)
    }

    override fun markSyncFailed(edit: ElementEdit) {
        delete(edit)
    }

    /* ----------------------- Undoable edits and undoing them -------------------------------- */

    override fun undo(edit: ElementEdit): Boolean {
        if (edit.isSynced) {
            // already uploaded
            val action = edit.action
            if (action !is IsActionRevertable) return false
            // first create the revert action, as ElementIdProvider will be deleted when deleting the edit
            val reverted = action.createReverted(getIdProvider(edit.id))
            Log.d(TAG, "Add revert ${edit.type.name} for ${edit.action.elementKeys.joinToString()}")
            // need to delete the original edit from history because this should not be undoable anymore
            delete(edit)
            // ... and add a new revert to the queue
            add(ElementEdit(0, edit.type, edit.originalGeometry, edit.source, nowAsEpochMilliseconds(), false, reverted, edit.isNearUserLocation))
        } else {
            // not uploaded yet
            Log.d(TAG, "Undo ${edit.type.name} for ${edit.action.elementKeys.joinToString()}")
            delete(edit)
        }
        return true
    }

    /* ------------------------------------ add/sync/delete ------------------------------------- */

    private fun add(edit: ElementEdit) {
        val addedEdit = lock.withLock {
            val edit = withUpToDateElementIds(edit)
            editsDB.put(edit)
            editElementsDB.put(edit.id, edit.action.elementKeys)
            val createdElementsCount = edit.action.newElementsCount
            elementIdProviderDB.assign(
                edit.id,
                createdElementsCount.nodes,
                createdElementsCount.ways,
                createdElementsCount.relations
            )
            edit
        }
        onAddedEdit(addedEdit)
    }

    private fun delete(edit: ElementEdit) {
        var edits = listOf<ElementEdit>()
        var ids: List<Long> = listOf()
        lock.withLock {
            val edit = withUpToDateElementIds(edit)
            edits = getEditsBasedOnElementsCreatedByEdit(edit)

            ids = edits.map { it.id }

            editsDB.deleteAll(ids)
            editElementsDB.deleteAll(ids)
        }

        onDeletedEdits(edits)

        /* must be deleted after the callback because the callback might want to get the id provider
           for that edit */
        elementIdProviderDB.deleteAll(ids)
    }

    private fun getEditsBasedOnElementsCreatedByEdit(edit: ElementEdit): List<ElementEdit> {
        val result = mutableListOf<ElementEdit>()

        val createdElementKeys = elementIdProviderDB.get(edit.id).getAll()
        val editsBasedOnThese = createdElementKeys
            .flatMapTo(HashSet()) { editElementsDB.getAllByElement(it.type, it.id) }
            .mapNotNull { editsDB.get(it) }
            .filter { it.id != edit.id }

        // deep first
        for (e in editsBasedOnThese) {
            result += getEditsBasedOnElementsCreatedByEdit(e)
        }
        result += edit

        return result
    }

    /* ------------------------------------ Listeners ------------------------------------------- */

    override fun addListener(listener: ElementEditsSource.Listener) {
        listeners.add(listener)
    }
    override fun removeListener(listener: ElementEditsSource.Listener) {
        listeners.remove(listener)
    }

    private fun onAddedEdit(edit: ElementEdit) {
        listeners.forEach { it.onAddedEdit(edit) }
    }

    private fun onSyncedEdit(edit: ElementEdit) {
        listeners.forEach { it.onSyncedEdit(edit) }
    }

    private fun onDeletedEdits(edits: List<ElementEdit>) {
        listeners.forEach { it.onDeletedEdits(edits) }
    }

    companion object {
        private const val TAG = "ElementEditsController"
    }
}
