package flagent.sample.featureflags

import com.flagent.annotations.FeatureFlag

interface Checkout {
    fun label(): String
}

@FeatureFlag("new_checkout_flow", enabled = true)
class NewCheckout : Checkout {
    override fun label(): String = "new checkout"
}

@FeatureFlag("new_checkout_flow", enabled = false)
class LegacyCheckout : Checkout {
    override fun label(): String = "legacy checkout"
}
