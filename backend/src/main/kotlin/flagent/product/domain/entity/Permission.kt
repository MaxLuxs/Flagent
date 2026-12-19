package flagent.product.domain.entity

/**
 * Granular permissions for RBAC.
 * Maps to spec: flags:read, flags:write, segments:read, etc.
 */
enum class Permission {
    FLAGS_READ,
    FLAGS_WRITE,
    FLAGS_DELETE,
    SEGMENTS_READ,
    SEGMENTS_WRITE,
    TENANTS_READ,
    TENANTS_WRITE,
    METRICS_READ,
    SETTINGS_READ,
    SETTINGS_WRITE,
    BILLING_READ
}
