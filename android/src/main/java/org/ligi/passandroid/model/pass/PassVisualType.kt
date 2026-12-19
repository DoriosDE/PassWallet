package org.ligi.passandroid.model.pass

enum class PassVisualType {
    DEFAULT,

    /** proves who its holder is, e.g. a membership card - shown like an ID card */
    CREDENTIAL,

    /** an old store-card layout (e.g. Renfe cards) - shown with logo and fields placed like the printed card */
    LEGACY_STORE_CARD,
}
