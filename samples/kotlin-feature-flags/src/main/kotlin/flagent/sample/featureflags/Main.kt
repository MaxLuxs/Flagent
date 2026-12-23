package flagent.sample.featureflags

import com.flagent.enhanced.entry.Flagent
import com.flagent.featureflags.FeatureFlagBindings
import kotlinx.coroutines.runBlocking

fun main() = runBlocking {
    val baseUrl = System.getenv("FLAGENT_BASE_URL") ?: "http://localhost:18000/api/v1"
    val client = Flagent.builder()
        .baseUrl(baseUrl)
        .cache(false)
        .build()
    val enabled = client.isEnabled(FeatureFlagBindings.NEW_CHECKOUT_FLOW, "user123")
    val checkout = FeatureFlagBindings.checkout(enabled)
    println("flag=${FeatureFlagBindings.NEW_CHECKOUT_FLOW} enabled=$enabled impl=${checkout.label()}")
}
