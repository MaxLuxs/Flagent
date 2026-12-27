package flagent.service.adapter

import flagent.domain.IFlagEvaluator
import flagent.domain.entity.Flag
import flagent.domain.usecase.EvaluateFlagUseCase
import flagent.domain.value.EvaluationContext
import flagent.evaluator.FlagEvaluator
import java.util.concurrent.ConcurrentHashMap

/**
 * Adapter: implements domain IFlagEvaluator using shared FlagEvaluator.
 * Application/infra layer - domain does not depend on this.
 */
class SharedFlagEvaluatorAdapter : IFlagEvaluator {
    private val flagEvaluator = FlagEvaluator()
    private val evaluableByFlagId = ConcurrentHashMap<Int, CachedEvaluable>()

    override fun evaluate(
        flag: Flag,
        context: EvaluationContext,
        enableDebug: Boolean
    ): EvaluateFlagUseCase.EvaluationResult {
        val evaluableFlag = evaluableFor(flag)
        val rawContext = context.entityContext
        val evalContext = FlagEvaluator.EvalContext(
            entityID = context.entityID.value,
            entityType = context.entityType,
            entityContext = if (rawContext.isNullOrEmpty()) {
                emptyMap()
            } else {
                rawContext.mapValues { it.value.toString() }
            }
        )
        val sharedResult = flagEvaluator.evaluate(evaluableFlag, evalContext, enableDebug)
        return EvaluateFlagUseCase.EvaluationResult(
            variantID = sharedResult.variantID,
            segmentID = sharedResult.segmentID,
            debugLogs = if (!enableDebug || sharedResult.debugLogs.isEmpty()) {
                emptyList()
            } else {
                sharedResult.debugLogs.map { log ->
                    EvaluateFlagUseCase.SegmentDebugLog(
                        segmentID = log.segmentID,
                        message = log.message
                    )
                }
            }
        )
    }

    private fun evaluableFor(flag: Flag): FlagEvaluator.EvaluableFlag {
        val cached = evaluableByFlagId[flag.id]
        if (cached != null && cached.flag === flag) {
            return cached.evaluable
        }
        val evaluable = EvaluatorAdapter.toEvaluableFlag(flag)
        evaluableByFlagId[flag.id] = CachedEvaluable(flag, evaluable)
        return evaluable
    }

    private class CachedEvaluable(
        val flag: Flag,
        val evaluable: FlagEvaluator.EvaluableFlag
    )
}
