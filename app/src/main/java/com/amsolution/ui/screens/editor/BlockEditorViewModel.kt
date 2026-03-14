package com.amsolution.ui.screens.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amsolution.data.models.*
import com.amsolution.data.repository.AlgorithmRepository
import com.amsolution.engine.nlp.NLPConversionState
import com.amsolution.engine.nlp.NLPService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BlockEditorViewModel @Inject constructor(
    private val algorithmRepository: AlgorithmRepository,
    private val nlpService: NLPService
) : ViewModel() {

    private val _uiState = MutableStateFlow(BlockEditorUiState())
    val uiState: StateFlow<BlockEditorUiState> = _uiState.asStateFlow()

    private var pendingParentBlock: Block? = null

    fun loadAlgorithm(algorithmId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val algorithm = algorithmRepository.getAlgorithmById(algorithmId)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    savedAlgorithmId = algorithmId,
                    algorithmName = algorithm?.name ?: "",
                    rootBlock = algorithm?.rootBlock,
                    isDirty = false
                )
            }
        }
    }

    fun addBlockFromTemplate(template: com.amsolution.data.models.BlockTemplate) {
        val newBlock = createBlockFromTemplate(template)
        val parent = pendingParentBlock

        _uiState.update { state ->
            val updatedRoot = if (parent == null) {
                // 루트에 추가 (트리거만 가능)
                if (newBlock is TriggerBlock) {
                    newBlock
                } else {
                    // 루트가 없으면 에러 - 실제로는 UI에서 막아야 함
                    state.rootBlock
                }
            } else {
                // 부모 블록에 자식으로 추가
                state.rootBlock?.let { root ->
                    addChildToBlock(root, parent.id, newBlock) as? TriggerBlock ?: root
                }
            }
            state.copy(
                rootBlock = updatedRoot,
                isDirty = true
            )
        }
        pendingParentBlock = null
    }

    fun setParentForNextBlock(parent: Block) {
        pendingParentBlock = parent
    }

    fun editBlock(block: Block) {
        // ScratchEditorScreen에서 editingBlock state로 처리
    }

    fun updateBlockParams(block: Block, newParams: Map<String, BlockParam>) {
        _uiState.update { state ->
            val updatedRoot = state.rootBlock?.let { root ->
                updateParamsInTree(root, block.id, newParams) as? TriggerBlock ?: root
            }
            state.copy(rootBlock = updatedRoot, isDirty = true)
        }
    }

    private fun updateParamsInTree(root: Block, targetId: String, newParams: Map<String, BlockParam>): Block {
        if (root.id == targetId) {
            return when (root) {
                is TriggerBlock -> root.copy(params = newParams)
                is ConditionBlock -> root.copy(params = newParams)
                is ActionBlock -> root.copy(params = newParams)
            }
        }
        val updatedChildren = root.children.map { updateParamsInTree(it, targetId, newParams) }
        val withChildren = root.withChildren(updatedChildren)
        if (withChildren is ConditionBlock) {
            val updatedElseIf = withChildren.elseIfBranches.map {
                updateParamsInTree(it, targetId, newParams) as? ConditionBlock ?: it
            }
            val updatedElse = withChildren.elseBranch.map { updateParamsInTree(it, targetId, newParams) }
            return withChildren.copy(elseIfBranches = updatedElseIf, elseBranch = updatedElse)
        }
        return withChildren
    }

    fun deleteBlock(block: Block) {
        _uiState.update { state ->
            val updatedRoot = when {
                state.rootBlock?.id == block.id -> null
                state.rootBlock != null -> removeBlock(state.rootBlock, block.id) as? TriggerBlock
                else -> null
            }
            state.copy(rootBlock = updatedRoot, isDirty = true)
        }
    }

    fun convertFromNaturalLanguage(text: String) {
        viewModelScope.launch {
            nlpService.convertToBlocks(text)
                .collect { conversionState ->
                    when (conversionState) {
                        is NLPConversionState.Loading -> {
                            _uiState.update {
                                it.copy(nlpProcessing = true, nlpMessage = conversionState.message)
                            }
                        }
                        is NLPConversionState.Success -> {
                            _uiState.update {
                                it.copy(
                                    nlpProcessing = false,
                                    nlpMessage = "",
                                    rootBlock = conversionState.blocks.rootTrigger,
                                    algorithmName = conversionState.blocks.name.ifEmpty { it.algorithmName },
                                    isDirty = true
                                )
                            }
                        }
                        is NLPConversionState.Error -> {
                            _uiState.update {
                                it.copy(
                                    nlpProcessing = false,
                                    nlpMessage = "",
                                    errorMessage = conversionState.message
                                )
                            }
                        }
                    }
                }
        }
    }

    fun saveAlgorithm(name: String, description: String) {
        viewModelScope.launch {
            val root = _uiState.value.rootBlock ?: return@launch
            val algorithm = Algorithm(
                id = _uiState.value.savedAlgorithmId ?: "",
                name = name,
                description = description,
                rootBlock = root
            )
            val savedId = algorithmRepository.saveAlgorithm(algorithm)
            _uiState.update {
                it.copy(
                    savedAlgorithmId = savedId,
                    algorithmName = name,
                    isDirty = false
                )
            }
        }
    }

    private fun createBlockFromTemplate(template: com.amsolution.data.models.BlockTemplate): Block {
        val defaultParams = template.parameterDefs
            .filter { it.defaultValue != null }
            .associate { it.key to it.defaultValue!! }

        return when (template.type) {
            BlockType.TRIGGER -> TriggerBlock(
                label = template.label,
                description = template.description,
                triggerKind = template.triggerKind!!,
                params = defaultParams
            )
            BlockType.CONDITION -> ConditionBlock(
                label = template.label,
                description = template.description,
                conditionKind = template.conditionKind!!,
                params = defaultParams
            )
            BlockType.ACTION -> ActionBlock(
                label = template.label,
                description = template.description,
                actionKind = template.actionKind!!,
                params = defaultParams
            )
        }
    }

    private fun addChildToBlock(root: Block, parentId: String, newChild: Block): Block {
        if (root.id == parentId) {
            return root.withChildren(root.children + newChild)
        }

        val updatedChildren = root.children.map { child ->
            addChildToBlock(child, parentId, newChild)
        }

        val withUpdatedChildren = root.withChildren(updatedChildren)

        // ConditionBlock의 elseIf/else도 처리
        if (withUpdatedChildren is ConditionBlock) {
            val updatedElseIf = withUpdatedChildren.elseIfBranches.map { elseIf ->
                addChildToBlock(elseIf, parentId, newChild) as? ConditionBlock ?: elseIf
            }
            val updatedElse = withUpdatedChildren.elseBranch.map { elseBlock ->
                addChildToBlock(elseBlock, parentId, newChild)
            }
            return withUpdatedChildren.copy(
                elseIfBranches = updatedElseIf,
                elseBranch = updatedElse
            )
        }

        return withUpdatedChildren
    }

    private fun removeBlock(root: Block, targetId: String): Block {
        val filteredChildren = root.children
            .filter { it.id != targetId }
            .map { removeBlock(it, targetId) }

        val withFiltered = root.withChildren(filteredChildren)

        if (withFiltered is ConditionBlock) {
            val filteredElseIf = withFiltered.elseIfBranches
                .filter { it.id != targetId }
                .map { removeBlock(it, targetId) as? ConditionBlock ?: it }
            val filteredElse = withFiltered.elseBranch
                .filter { it.id != targetId }
                .map { removeBlock(it, targetId) }
            return withFiltered.copy(
                elseIfBranches = filteredElseIf,
                elseBranch = filteredElse
            )
        }

        return withFiltered
    }
}

data class BlockEditorUiState(
    val isLoading: Boolean = false,
    val savedAlgorithmId: String? = null,
    val algorithmName: String = "",
    val rootBlock: TriggerBlock? = null,
    val isDirty: Boolean = false,
    val nlpProcessing: Boolean = false,
    val nlpMessage: String = "",
    val errorMessage: String? = null
)
