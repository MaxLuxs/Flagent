package flagent

// normalizeEvalCacheJSON copies eval-cache field names onto the OpenAPI names
// expected by generated models. Live /export/eval_cache/json uses flagId,
// segmentId, and variantId; generated Go models require flagID, segmentID, variantID.
func normalizeEvalCacheJSON(v interface{}) {
	switch t := v.(type) {
	case map[string]interface{}:
		copyJSONAlias(t, "flagId", "flagID")
		copyJSONAlias(t, "segmentId", "segmentID")
		copyJSONAlias(t, "variantId", "variantID")
		for _, child := range t {
			normalizeEvalCacheJSON(child)
		}
	case []interface{}:
		for _, child := range t {
			normalizeEvalCacheJSON(child)
		}
	}
}

func copyJSONAlias(m map[string]interface{}, from, to string) {
	if _, exists := m[to]; exists {
		return
	}
	if v, ok := m[from]; ok {
		m[to] = v
	}
}
