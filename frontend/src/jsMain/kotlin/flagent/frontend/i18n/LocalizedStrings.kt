package flagent.frontend.i18n

import flagent.frontend.state.LanguageState

/**
 * Localization strings for Flagent Frontend
 */
object LocalizedStrings {
    // Current locale, persisted via LanguageState (default: ru/en from storage)
    var currentLocale: String
        get() = LanguageState.current.value
        set(value) {
            LanguageState.set(value)
        }
    
    // Navigation
    val home: String get() = when (currentLocale) {
        "ru" -> "Главная"
        "zh" -> "首页"
        else -> "Home"
    }

    fun flagNumber(id: Int): String = when (currentLocale) {
        "ru" -> "Флаг #$id"
        "zh" -> "开关 #$id"
        else -> "Flag #$id"
    }
    
    val api: String get() = "API"
    val docs: String get() = when (currentLocale) {
        "ru" -> "Документация"
        "zh" -> "文档"
        else -> "Docs"
    }
    
    // Flags List
    val featureFlags: String get() = when (currentLocale) {
        "ru" -> "Feature Flags"
        "zh" -> "功能开关"
        else -> "Feature Flags"
    }

    fun featureFlagCount(n: Long): String = when (currentLocale) {
        "ru" -> "$n ${ruCountWord(n.toInt(), "флаг", "флага", "флагов")}"
        "zh" -> "$n 个开关"
        else -> if (n == 1L) "1 feature flag" else "$n feature flags"
    }
    
    val createNewFlag: String get() = when (currentLocale) {
        "ru" -> "Создать новый флаг"
        "zh" -> "新建开关"
        else -> "Create New Flag"
    }

    val featureFlagsTooltipTitle: String get() = when (currentLocale) {
        "ru" -> "Feature Flags"
        "zh" -> "功能开关"
        else -> "Feature Flags"
    }

    val featureFlagsTooltipDescription: String get() = when (currentLocale) {
        "ru" -> "Feature flags (feature toggles) позволяют управлять rollout новых функций, запускать A/B тесты и безопасно откатывать изменения без деплоя нового кода."
        "zh" -> "功能开关用于控制新功能发布、运行 A/B 测试，并在不部署新代码的情况下安全回滚。"
        else -> "Feature flags (feature toggles) allow you to control the rollout of new features, run A/B tests, and safely rollback changes without deploying new code."
    }

    val featureFlagsTooltipDetails: String get() = when (currentLocale) {
        "ru" -> "Создайте флаг, введя описание. Система автоматически сгенерирует уникальный ключ. Вы можете включать/выключать флаги, создавать сегменты для таргетинга и настраивать распределения для постепенных rollout."
        "zh" -> "输入描述即可创建开关，系统会自动生成唯一 key。你可以启用或关闭开关、创建定向分群，并设置逐步放量的分流。"
        else -> "Create a flag by entering a description. The system will generate a unique key automatically. You can enable/disable flags, create segments for targeting, and set up distributions for gradual rollouts."
    }

    val featureFlagsSubtitle: String get() = when (currentLocale) {
        "ru" -> "Создавайте и управляйте feature flags для контроля выкатки и A/B тестов"
        "zh" -> "创建并管理功能开关，用于控制发布和 A/B 测试"
        else -> "Create and manage feature flags to control rollouts and A/B tests"
    }
    
    val flagDescription: String get() = when (currentLocale) {
        "ru" -> "Описание флага"
        "zh" -> "开关描述"
        else -> "Flag description"
    }
    
    val enterFlagDescriptionPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Введите описание флага..."
        "zh" -> "输入开关描述..."
        else -> "Enter flag description..."
    }

    val createFlag: String get() = when (currentLocale) {
        "ru" -> "Создать флаг"
        "zh" -> "创建开关"
        else -> "Create Flag"
    }
    val createFlagHelp: String get() = when (currentLocale) {
        "ru" -> "Создаёт boolean-флаг с вариантом on и rollout 100%. Включи его на следующей странице перед оценкой."
        "zh" -> "创建一个带 on 变体、100% 放量的布尔开关。请在下一页启用后再做评估。"
        else -> "Creates a boolean flag with variant on and 100% rollout. Enable it on the next page before evaluation."
    }
    val createFirstFlag: String get() = when (currentLocale) {
        "ru" -> "Создай первый флаг"
        "zh" -> "创建第一个开关"
        else -> "Create your first flag"
    }

    val emptyFlagsDescription: String get() = when (currentLocale) {
        "ru" -> "Добавьте feature flag для управления выкаткой, A/B тестами и безопасного отката без деплоя."
        "zh" -> "添加功能开关以控制发布、运行 A/B 测试，并在不重新部署的情况下安全回滚。"
        else -> "Add a feature flag to control rollouts, run A/B tests, and roll back safely without redeploying."
    }

    val gettingStartedGuideLink: String get() = when (currentLocale) {
        "ru" -> "Руководство: первый флаг"
        "zh" -> "入门指南"
        else -> "Getting started guide"
    }

    val backToSite: String get() = when (currentLocale) {
        "ru" -> "Назад на сайт"
        "zh" -> "返回站点"
        else -> "Back to site"
    }

    val openDocumentation: String get() = when (currentLocale) {
        "ru" -> "Документация"
        "zh" -> "文档"
        else -> "Documentation"
    }
    
    val creating: String get() = when (currentLocale) {
        "ru" -> "Создание..."
        "zh" -> "正在创建..."
        else -> "Creating..."
    }

    val saving: String get() = when (currentLocale) {
        "ru" -> "Сохранение..."
        "zh" -> "正在保存..."
        else -> "Saving..."
    }

    val deleting: String get() = when (currentLocale) {
        "ru" -> "Удаление..."
        "zh" -> "正在删除..."
        else -> "Deleting..."
    }

    val confirmDelete: String get() = when (currentLocale) {
        "ru" -> "Подтвердить удаление"
        "zh" -> "确认删除"
        else -> "Confirm Delete"
    }

    val confirmToggleFlagTitle: String get() = when (currentLocale) {
        "ru" -> "Переключить флаг?"
        "zh" -> "切换开关？"
        else -> "Toggle flag?"
    }

    val confirmToggleFlagMessage: String get() = when (currentLocale) {
        "ru" -> "Вы действительно хотите переключить статус флага (включить/выключить)?"
        "zh" -> "确定要切换此开关（启用/关闭）？"
        else -> "Do you really want to toggle this flag (enable/disable)?"
    }

    val confirmToggleFlagYes: String get() = when (currentLocale) {
        "ru" -> "Да"
        "zh" -> "是"
        else -> "Yes"
    }

    val confirmToggleFlagNo: String get() = when (currentLocale) {
        "ru" -> "Нет"
        "zh" -> "否"
        else -> "No"
    }

    val moreOptions: String get() = when (currentLocale) {
        "ru" -> "Еще варианты..."
        "zh" -> "更多选项..."
        else -> "More options..."
    }

    val createSimpleBooleanFlag: String get() = when (currentLocale) {
        "ru" -> "Создать простой булевый флаг"
        "zh" -> "创建简单布尔开关"
        else -> "Create Simple Boolean Flag"
    }

    val createFlagModalTitle: String get() = when (currentLocale) {
        "ru" -> "Выберите тип флага"
        "zh" -> "选择开关类型"
        else -> "Choose flag type"
    }

    val createFlagTypeBooleanTitle: String get() = when (currentLocale) {
        "ru" -> "Булевый флаг"
        "zh" -> "布尔开关"
        else -> "Boolean flag"
    }

    val createFlagTypeBooleanDescription: String get() = when (currentLocale) {
        "ru" -> "Включено/выключено. Подходит для kill switch и простых фич."
        "zh" -> "开/关。适合紧急关闭和简单功能切换。"
        else -> "On/off. Best for kill switches and simple feature toggles."
    }

    val createFlagTypeFullFormTitle: String get() = when (currentLocale) {
        "ru" -> "Полная форма"
        "zh" -> "完整表单"
        else -> "Full form"
    }

    val createFlagTypeFullFormDescription: String get() = when (currentLocale) {
        "ru" -> "Описание и ключ вручную, затем настройка вариантов и сегментов."
        "zh" -> "手动输入描述和 key，然后配置变体和分群。"
        else -> "Enter description and key manually, then configure variants and segments."
    }
    val createFlagTypeAbTestTitle: String get() = when (currentLocale) {
        "ru" -> "A/B тест"
        "zh" -> "A/B 测试"
        else -> "A/B test"
    }
    val createFlagTypeAbTestDescription: String get() = when (currentLocale) {
        "ru" -> "Два и более варианта с распределением трафика. Для экспериментов."
        "zh" -> "两个及以上变体并分流。用于实验。"
        else -> "Two or more variants with traffic split. For experiments."
    }
    val createFlagTypeNumericTitle: String get() = when (currentLocale) {
        "ru" -> "Числовой флаг"
        "zh" -> "数值开关"
        else -> "Numeric flag"
    }
    val createFlagTypeNumericDescription: String get() = when (currentLocale) {
        "ru" -> "Значение — число. Лимиты, пороги, настройки."
        "zh" -> "值为数字。用于限额、阈值和配置。"
        else -> "Value is a number. Limits, thresholds, config."
    }
    val createFlagTypeStringJsonTitle: String get() = when (currentLocale) {
        "ru" -> "Строка / JSON"
        "zh" -> "字符串 / JSON"
        else -> "String / JSON"
    }
    val createFlagTypeStringJsonDescription: String get() = when (currentLocale) {
        "ru" -> "Текстовое или JSON-значение. Конфиги, payload."
        "zh" -> "文本或 JSON 值。用于配置和载荷。"
        else -> "Text or JSON value. Configs, payload."
    }

    val createFromTemplate: String get() = when (currentLocale) {
        "ru" -> "Создать из шаблона"
        "zh" -> "从模板创建"
        else -> "Create from Template"
    }
    
    val simpleOnOff: String get() = when (currentLocale) {
        "ru" -> "Простой (вкл/выкл)"
        "zh" -> "简单（开/关）"
        else -> "Simple (on/off)"
    }
    
    val gradualRollout: String get() = when (currentLocale) {
        "ru" -> "Постепенный rollout"
        "zh" -> "逐步放量"
        else -> "Gradual rollout"
    }
    
    val abTest: String get() = when (currentLocale) {
        "ru" -> "A/B тест"
        "zh" -> "A/B 测试"
        else -> "A/B test"
    }
    
    val searchFlags: String get() = when (currentLocale) {
        "ru" -> "Поиск флагов..."
        "zh" -> "搜索开关..."
        else -> "Search flags..."
    }

    val searchFlagsDetailedPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Поиск по описанию..."
        "zh" -> "按描述搜索..."
        else -> "Search by description..."
    }

    val keyExactPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Ключ (точное совпадение)"
        "zh" -> "Key（精确）"
        else -> "Key (exact)"
    }

    val allStatus: String get() = when (currentLocale) {
        "ru" -> "Все статусы"
        "zh" -> "全部状态"
        else -> "All Status"
    }
    
    val allFlags: String get() = when (currentLocale) {
        "ru" -> "Все флаги"
        "zh" -> "全部开关"
        else -> "All Flags"
    }
    
    val enabledFlags: String get() = when (currentLocale) {
        "ru" -> "Включенные"
        "zh" -> "已启用"
        else -> "Enabled"
    }
    
    val disabledFlags: String get() = when (currentLocale) {
        "ru" -> "Выключенные"
        "zh" -> "已关闭"
        else -> "Disabled"
    }

    val filterByTags: String get() = when (currentLocale) {
        "ru" -> "Фильтр по тегам"
        "zh" -> "按标签筛选"
        else -> "Filter by tags"
    }

    val pageOf: String get() = when (currentLocale) {
        "ru" -> "из"
        "zh" -> "/"
        else -> "of"
    }

    val previous: String get() = when (currentLocale) {
        "ru" -> "Назад"
        "zh" -> "上一页"
        else -> "Previous"
    }

    val next: String get() = when (currentLocale) {
        "ru" -> "Вперёд"
        "zh" -> "下一页"
        else -> "Next"
    }

    val enableSelected: String get() = when (currentLocale) {
        "ru" -> "Включить выбранные"
        "zh" -> "启用所选"
        else -> "Enable selected"
    }

    val disableSelected: String get() = when (currentLocale) {
        "ru" -> "Выключить выбранные"
        "zh" -> "关闭所选"
        else -> "Disable selected"
    }

    val clearSelection: String get() = when (currentLocale) {
        "ru" -> "Снять выделение"
        "zh" -> "清除选择"
        else -> "Clear selection"
    }

    val bulkEnableConfirm: String get() = when (currentLocale) {
        "ru" -> "Включить выбранные флаги?"
        "zh" -> "启用所选开关？"
        else -> "Enable selected flags?"
    }

    val bulkDisableConfirm: String get() = when (currentLocale) {
        "ru" -> "Выключить выбранные флаги?"
        "zh" -> "关闭所选开关？"
        else -> "Disable selected flags?"
    }

    val flatList: String get() = when (currentLocale) {
        "ru" -> "Плоский список"
        "zh" -> "平铺列表"
        else -> "Flat list"
    }

    val groupByTags: String get() = when (currentLocale) {
        "ru" -> "По тегам"
        "zh" -> "按标签"
        else -> "By tags"
    }

    val noTagsGroup: String get() = when (currentLocale) {
        "ru" -> "Без тегов"
        "zh" -> "无标签"
        else -> "No tags"
    }

    val savedViews: String get() = when (currentLocale) {
        "ru" -> "Сохранённые представления"
        "zh" -> "已保存视图"
        else -> "Saved views"
    }

    val saveCurrentView: String get() = when (currentLocale) {
        "ru" -> "Сохранить текущее"
        "zh" -> "保存当前视图"
        else -> "Save current view"
    }

    val viewName: String get() = when (currentLocale) {
        "ru" -> "Название"
        "zh" -> "视图名称"
        else -> "View name"
    }

    val quickFilterExperiments: String get() = when (currentLocale) {
        "ru" -> "Эксперименты"
        "zh" -> "实验"
        else -> "Experiments"
    }

    val quickFilterWithSegments: String get() = when (currentLocale) {
        "ru" -> "С сегментами"
        "zh" -> "带分群"
        else -> "With segments"
    }

    val exportFilters: String get() = when (currentLocale) {
        "ru" -> "Экспорт фильтров"
        "zh" -> "导出筛选"
        else -> "Export filters"
    }

    val copyShareLink: String get() = when (currentLocale) {
        "ru" -> "Копировать ссылку"
        "zh" -> "复制分享链接"
        else -> "Copy share link"
    }

    val filtersCopied: String get() = when (currentLocale) {
        "ru" -> "Фильтры скопированы"
        "zh" -> "筛选条件已复制"
        else -> "Filters copied"
    }
    
    val showDeletedFlags: String get() = when (currentLocale) {
        "ru" -> "Показать архивные флаги"
        "zh" -> "显示已归档开关"
        else -> "Show archived flags"
    }
    
    val hideDeletedFlags: String get() = when (currentLocale) {
        "ru" -> "Скрыть архивные флаги"
        "zh" -> "隐藏已归档开关"
        else -> "Hide archived flags"
    }
    
    val deletedFlags: String get() = when (currentLocale) {
        "ru" -> "Архивные флаги"
        "zh" -> "已归档开关"
        else -> "Archived flags"
    }
    
    val restore: String get() = when (currentLocale) {
        "ru" -> "Восстановить"
        "zh" -> "恢复"
        else -> "Restore"
    }
    
    val loading: String get() = when (currentLocale) {
        "ru" -> "Загрузка..."
        "zh" -> "加载中..."
        else -> "Loading..."
    }
    
    val noFlags: String get() = when (currentLocale) {
        "ru" -> "Флаги не найдены"
        "zh" -> "未找到开关"
        else -> "No flags found"
    }

    val tryAdjustingSearchOrFilters: String get() = when (currentLocale) {
        "ru" -> "Попробуйте изменить запрос поиска или фильтры"
        "zh" -> "请调整搜索或筛选"
        else -> "Try adjusting your search or filters"
    }
    
    val noDeletedFlags: String get() = when (currentLocale) {
        "ru" -> "Архивных флагов нет"
        "zh" -> "没有已归档开关"
        else -> "No archived flags"
    }

    val noTags: String get() = when (currentLocale) {
        "ru" -> "Нет тегов"
        "zh" -> "无标签"
        else -> "No tags"
    }

    val flagId: String get() = when (currentLocale) {
        "ru" -> "ID флага"
        "zh" -> "开关 ID"
        else -> "Flag ID"
    }

    val tags: String get() = when (currentLocale) {
        "ru" -> "Теги"
        "zh" -> "标签"
        else -> "Tags"
    }

    val lastUpdatedBy: String get() = when (currentLocale) {
        "ru" -> "Кто обновил"
        "zh" -> "最后更新人"
        else -> "Last Updated By"
    }

    val updatedAt: String get() = when (currentLocale) {
        "ru" -> "Когда обновлено"
        "zh" -> "更新时间"
        else -> "Updated At"
    }

    val updatedAtUtc: String get() = when (currentLocale) {
        "ru" -> "Когда обновлено (UTC)"
        "zh" -> "更新时间（UTC）"
        else -> "Updated At (UTC)"
    }

    val status: String get() = when (currentLocale) {
        "ru" -> "Статус"
        "zh" -> "状态"
        else -> "Status"
    }

    val action: String get() = when (currentLocale) {
        "ru" -> "Действие"
        "zh" -> "操作"
        else -> "Action"
    }
    
    val enabled: String get() = when (currentLocale) {
        "ru" -> "Включен"
        "zh" -> "已启用"
        else -> "Enabled"
    }
    
    val disabled: String get() = when (currentLocale) {
        "ru" -> "Выключен"
        "zh" -> "已关闭"
        else -> "Disabled"
    }
    
    val segments: String get() = when (currentLocale) {
        "ru" -> "Сегменты"
        "zh" -> "分群"
        else -> "Segments"
    }
    
    val variants: String get() = when (currentLocale) {
        "ru" -> "Варианты"
        "zh" -> "变体"
        else -> "Variants"
    }
    
    val view: String get() = when (currentLocale) {
        "ru" -> "Просмотр"
        "zh" -> "查看"
        else -> "View"
    }
    
    val edit: String get() = when (currentLocale) {
        "ru" -> "Редактировать"
        "zh" -> "编辑"
        else -> "Edit"
    }
    
    val delete: String get() = when (currentLocale) {
        "ru" -> "Удалить"
        "zh" -> "删除"
        else -> "Delete"
    }
    
    val history: String get() = when (currentLocale) {
        "ru" -> "История"
        "zh" -> "历史"
        else -> "History"
    }

    val anomalies: String get() = when (currentLocale) {
        "ru" -> "Аномалии"
        "zh" -> "异常"
        else -> "Anomalies"
    }

    val debug: String get() = when (currentLocale) {
        "ru" -> "Отладка"
        "zh" -> "调试"
        else -> "Debug"
    }
    
    val save: String get() = when (currentLocale) {
        "ru" -> "Сохранить"
        "zh" -> "保存"
        else -> "Save"
    }

    val create: String get() = when (currentLocale) {
        "ru" -> "Создать"
        "zh" -> "创建"
        else -> "Create"
    }
    
    val cancel: String get() = when (currentLocale) {
        "ru" -> "Отмена"
        "zh" -> "取消"
        else -> "Cancel"
    }

    // Editors
    val jsonValid: String get() = when (currentLocale) {
        "ru" -> "JSON валиден"
        "zh" -> "有效 JSON"
        else -> "Valid JSON"
    }

    val jsonInvalid: String get() = when (currentLocale) {
        "ru" -> "Невалидный JSON"
        "zh" -> "无效 JSON"
        else -> "Invalid JSON"
    }

    fun invalidJsonWithReason(reason: String?): String = when (currentLocale) {
        "ru" -> "Невалидный JSON: ${reason ?: ""}".trimEnd()
        "zh" -> "无效 JSON：${reason ?: ""}".trimEnd()
        else -> "Invalid JSON: ${reason ?: ""}".trimEnd()
    }

    val jsonHelperText: String get() = when (currentLocale) {
        "ru" -> "Введите пары ключ/значение JSON без внешних фигурных скобок, например: \"key\": \"value\". Валидация выполняется в реальном времени."
        "zh" -> "输入不含外层花括号的 JSON 键值对，例如 \"key\": \"value\"。JSON 会实时校验。"
        else -> "Enter JSON key/value pairs without outer braces, e.g., \"key\": \"value\". JSON is validated in real-time."
    }

    val markdownEditorLabel: String get() = when (currentLocale) {
        "ru" -> "Markdown редактор:"
        "zh" -> "Markdown 编辑器："
        else -> "Markdown Editor:"
    }

    val markdownPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Введите markdown текст..."
        "zh" -> "输入 Markdown 文本..."
        else -> "Enter markdown text..."
    }

    val previewLabel: String get() = when (currentLocale) {
        "ru" -> "Предпросмотр:"
        "zh" -> "预览："
        else -> "Preview:"
    }

    val noContent: String get() = when (currentLocale) {
        "ru" -> "Нет содержимого"
        "zh" -> "无内容"
        else -> "No content"
    }
    
    // Flag Editor
    val flagDetails: String get() = when (currentLocale) {
        "ru" -> "Детали флага"
        "zh" -> "开关详情"
        else -> "Flag Details"
    }

    val backToFlags: String get() = when (currentLocale) {
        "ru" -> "Назад к флагам"
        "zh" -> "返回开关列表"
        else -> "Back to Flags"
    }

    val recentFlags: String get() = when (currentLocale) {
        "ru" -> "Недавние флаги"
        "zh" -> "最近的开关"
        else -> "Recent flags"
    }

    val config: String get() = when (currentLocale) {
        "ru" -> "Конфигурация"
        "zh" -> "配置"
        else -> "Config"
    }

    val keyOptional: String get() = when (currentLocale) {
        "ru" -> "Ключ (опционально):"
        "zh" -> "Key（可选）："
        else -> "Key (optional):"
    }

    val keyWithColon: String get() = when (currentLocale) {
        "ru" -> "Ключ:"
        "zh" -> "Key："
        else -> "Key:"
    }

    val flagSettings: String get() = when (currentLocale) {
        "ru" -> "Настройки флага"
        "zh" -> "开关设置"
        else -> "Flag Settings"
    }

    val dataRecords: String get() = when (currentLocale) {
        "ru" -> "Записи данных"
        "zh" -> "数据记录"
        else -> "Data Records"
    }

    val flagDescriptionWithColon: String get() = when (currentLocale) {
        "ru" -> "Описание флага:"
        "zh" -> "开关描述："
        else -> "Flag Description:"
    }

    val entityType: String get() = when (currentLocale) {
        "ru" -> "Тип сущности:"
        "zh" -> "实体类型："
        else -> "Entity Type:"
    }

    val flagNotesPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Заметки в Markdown..."
        "zh" -> "Markdown 备注..."
        else -> "Enter markdown notes..."
    }
    val flagNotes: String get() = when (currentLocale) {
        "ru" -> "Заметки по флагу"
        "zh" -> "开关备注"
        else -> "Flag Notes"
    }

    val add: String get() = when (currentLocale) {
        "ru" -> "Добавить"
        "zh" -> "添加"
        else -> "Add"
    }

    val newTag: String get() = when (currentLocale) {
        "ru" -> "+ Новый тег"
        "zh" -> "+ 新标签"
        else -> "+ New Tag"
    }

    val noVariantsYet: String get() = when (currentLocale) {
        "ru" -> "Для этого флага еще не создано вариантов"
        "zh" -> "此功能开关还没有变体"
        else -> "No variants created for this feature flag yet"
    }

    val newSegment: String get() = when (currentLocale) {
        "ru" -> "Новый сегмент"
        "zh" -> "新分群"
        else -> "New Segment"
    }

    val noSegmentsYet: String get() = when (currentLocale) {
        "ru" -> "Для этого флага еще не создано сегментов"
        "zh" -> "此功能开关还没有分群"
        else -> "No segments created for this feature flag yet"
    }
    val noSegmentsInProject: String get() = when (currentLocale) {
        "ru" -> "В проекте пока нет сегментов. Создайте флаг и добавьте сегменты в его настройках."
        "zh" -> "项目中还没有分群。请创建开关并在其设置中添加分群。"
        else -> "No segments in project yet. Create a flag and add segments in its settings."
    }

    val dragToReorder: String get() = when (currentLocale) {
        "ru" -> "Перетащите для изменения порядка"
        "zh" -> "拖动以调整顺序"
        else -> "Drag to reorder"
    }

    val constraintsMatchAll: String get() = when (currentLocale) {
        "ru" -> "Ограничения (должны пройти ВСЕ)"
        "zh" -> "约束（需全部匹配）"
        else -> "Constraints (match ALL of them)"
    }

    val noConstraintsAllPass: String get() = when (currentLocale) {
        "ru" -> "Нет ограничений (пройдут ВСЕ)"
        "zh" -> "没有约束（全部通过）"
        else -> "No constraints (ALL will pass)"
    }

    val distribution: String get() = when (currentLocale) {
        "ru" -> "Распределение"
        "zh" -> "分流"
        else -> "Distribution"
    }

    val noDistributionYet: String get() = when (currentLocale) {
        "ru" -> "Распределение еще не задано"
        "zh" -> "还没有分流"
        else -> "No distribution yet"
    }

    val deleteFlagConfirm: String get() = when (currentLocale) {
        "ru" -> "Вы уверены, что хотите удалить этот feature flag?"
        "zh" -> "确定删除此功能开关？"
        else -> "Are you sure you want to delete this feature flag?"
    }

    val deleteFlag: String get() = when (currentLocale) {
        "ru" -> "Удалить флаг"
        "zh" -> "删除开关"
        else -> "Delete Flag"
    }

    val failedToDeleteFlag: String get() = when (currentLocale) {
        "ru" -> "Не удалось удалить флаг"
        "zh" -> "删除开关失败"
        else -> "Failed to delete flag"
    }
    
    val flagKey: String get() = when (currentLocale) {
        "ru" -> "Ключ флага"
        "zh" -> "开关 Key"
        else -> "Flag Key"
    }
    
    val description: String get() = when (currentLocale) {
        "ru" -> "Описание"
        "zh" -> "描述"
        else -> "Description"
    }
    
    val enableThisFlag: String get() = when (currentLocale) {
        "ru" -> "Включить этот флаг"
        "zh" -> "启用此开关"
        else -> "Enable this flag"
    }

    val flagEnabledSwitch: String get() = when (currentLocale) {
        "ru" -> "Флаг включён"
        "zh" -> "开关已启用"
        else -> "Flag enabled"
    }

    val flagDisabledHint: String get() = when (currentLocale) {
        "ru" -> "Флаг выключен. Включите его переключателем выше, затем оцените в Debug Console."
        "zh" -> "此开关已关闭。用上方开关打开后，再到调试控制台评估。"
        else -> "This flag is off. Turn it on with the switch above, then evaluate it in the Debug Console."
    }

    val dataRecordsHint: String get() = when (currentLocale) {
        "ru" -> "Сохранять записи evaluation для аналитики"
        "zh" -> "保存评估记录用于分析"
        else -> "Save evaluation records for analytics"
    }

    val evaluateBatch: String get() = when (currentLocale) {
        "ru" -> "Оценить пакет"
        "zh" -> "批量评估"
        else -> "Evaluate batch"
    }

    val variantResult: String get() = when (currentLocale) {
        "ru" -> "Вариант"
        "zh" -> "变体"
        else -> "Variant"
    }
    
    val addSegment: String get() = when (currentLocale) {
        "ru" -> "Добавить сегмент"
        "zh" -> "添加分群"
        else -> "Add Segment"
    }
    
    val addVariant: String get() = when (currentLocale) {
        "ru" -> "Добавить вариант"
        "zh" -> "添加变体"
        else -> "Add Variant"
    }

    val createVariant: String get() = when (currentLocale) {
        "ru" -> "Создать вариант"
        "zh" -> "创建变体"
        else -> "Create Variant"
    }

    val saveFlag: String get() = when (currentLocale) {
        "ru" -> "Сохранить флаг"
        "zh" -> "保存开关"
        else -> "Save Flag"
    }

    val saveVariant: String get() = when (currentLocale) {
        "ru" -> "Сохранить вариант"
        "zh" -> "保存变体"
        else -> "Save Variant"
    }

    val duplicateSegment: String get() = when (currentLocale) {
        "ru" -> "Дублировать"
        "zh" -> "复制"
        else -> "Duplicate"
    }
    val exportSegment: String get() = when (currentLocale) {
        "ru" -> "Экспорт"
        "zh" -> "导出"
        else -> "Export"
    }
    val saveSegmentSetting: String get() = when (currentLocale) {
        "ru" -> "Сохранить настройки сегмента"
        "zh" -> "保存分群设置"
        else -> "Save Segment Setting"
    }
    
    val addConstraint: String get() = when (currentLocale) {
        "ru" -> "Добавить ограничение"
        "zh" -> "添加约束"
        else -> "Add Constraint"
    }
    
    val addDistribution: String get() = when (currentLocale) {
        "ru" -> "Добавить распределение"
        "zh" -> "添加分流"
        else -> "Add Distribution"
    }
    
    val rollout: String get() = when (currentLocale) {
        "ru" -> "Rollout"
        "zh" -> "放量"
        else -> "Rollout"
    }
    
    val rolloutPercent: String get() = when (currentLocale) {
        "ru" -> "Процент Rollout"
        "zh" -> "放量百分比"
        else -> "Rollout Percent"
    }
    
    val constraints: String get() = when (currentLocale) {
        "ru" -> "Ограничения"
        "zh" -> "约束"
        else -> "Constraints"
    }
    
    val distributions: String get() = when (currentLocale) {
        "ru" -> "Распределения"
        "zh" -> "分流"
        else -> "Distributions"
    }
    
    val variantKey: String get() = when (currentLocale) {
        "ru" -> "Ключ варианта"
        "zh" -> "变体 Key"
        else -> "Variant Key"
    }
    
    val attachment: String get() = when (currentLocale) {
        "ru" -> "Вложение"
        "zh" -> "附件"
        else -> "Attachment"
    }
    
    val property: String get() = when (currentLocale) {
        "ru" -> "Свойство"
        "zh" -> "属性"
        else -> "Property"
    }
    
    val operator: String get() = when (currentLocale) {
        "ru" -> "Оператор"
        "zh" -> "运算符"
        else -> "Operator"
    }
    
    val value: String get() = when (currentLocale) {
        "ru" -> "Значение"
        "zh" -> "值"
        else -> "Value"
    }
    
    val percent: String get() = when (currentLocale) {
        "ru" -> "Процент"
        "zh" -> "百分比"
        else -> "Percent"
    }
    
    // Debug Console
    val debugConsole: String get() = when (currentLocale) {
        "ru" -> "Консоль отладки"
        "zh" -> "调试控制台"
        else -> "Debug Console"
    }

    val debugConsoleTooltipDescription: String get() = when (currentLocale) {
        "ru" -> "Консоль отладки позволяет тестировать evaluation флагов в реальном времени. Введите ID сущности, тип и контекст, чтобы увидеть назначенный вариант и причины."
        "zh" -> "调试控制台可实时测试开关评估。输入实体 ID、类型和上下文，查看会分配哪个变体以及原因。"
        else -> "The Debug Console allows you to test flag evaluation in real-time. Enter an entity ID, type, and context to see which variant would be assigned and why."
    }

    val debugConsoleTooltipDetails: String get() = when (currentLocale) {
        "ru" -> "Используйте это, чтобы проверить сегменты, ограничения и распределения перед выкладкой в production. Включите режим отладки для подробной информации о процессе evaluation."
        "zh" -> "用于在上线前确认分群、约束和分流是否正确。启用调试模式可查看详细评估信息。"
        else -> "Use this to verify that your segments, constraints, and distributions are working correctly before deploying to production. Enable debug mode to see detailed evaluation information."
    }

    val evaluation: String get() = when (currentLocale) {
        "ru" -> "Оценка"
        "zh" -> "评估"
        else -> "Evaluation"
    }

    val batchEvaluation: String get() = when (currentLocale) {
        "ru" -> "Пакетная оценка"
        "zh" -> "批量评估"
        else -> "Batch Evaluation"
    }

    val request: String get() = when (currentLocale) {
        "ru" -> "Запрос"
        "zh" -> "请求"
        else -> "Request"
    }

    val response: String get() = when (currentLocale) {
        "ru" -> "Ответ"
        "zh" -> "响应"
        else -> "Response"
    }

    val flagKeyWithColon: String get() = when (currentLocale) {
        "ru" -> "Ключ флага:"
        "zh" -> "开关 Key："
        else -> "Flag Key:"
    }

    val entityIdWithColon: String get() = when (currentLocale) {
        "ru" -> "ID сущности:"
        "zh" -> "实体 ID："
        else -> "Entity ID:"
    }

    val entityContextJsonWithColon: String get() = when (currentLocale) {
        "ru" -> "Контекст сущности (JSON):"
        "zh" -> "实体上下文（JSON）："
        else -> "Entity Context (JSON):"
    }

    val entityContextPlaceholderHint: String get() = when (currentLocale) {
        "ru" -> "Пример: user_id, region, tier — для проверки сегментов и ограничений по контексту."
        "zh" -> "例如 user_id、region、tier，用于按上下文做分群或约束定向。"
        else -> "Example: user_id, region, tier — use for segment/constraint targeting by context."
    }

    val entitiesJsonArrayWithColon: String get() = when (currentLocale) {
        "ru" -> "Сущности (JSON массив):"
        "zh" -> "实体（JSON 数组）："
        else -> "Entities (JSON array):"
    }

    val flagIdsCommaSeparated: String get() = when (currentLocale) {
        "ru" -> "ID флагов (через запятую):"
        "zh" -> "开关 ID（逗号分隔）："
        else -> "Flag IDs (comma-separated):"
    }

    val flagKeysCommaSeparated: String get() = when (currentLocale) {
        "ru" -> "Ключи флагов (через запятую):"
        "zh" -> "开关 Key（逗号分隔）："
        else -> "Flag Keys (comma-separated):"
    }

    val enableDebug: String get() = when (currentLocale) {
        "ru" -> "Включить отладку"
        "zh" -> "启用调试"
        else -> "Enable Debug"
    }

    val noResponseYet: String get() = when (currentLocale) {
        "ru" -> "Ответа пока нет"
        "zh" -> "尚无响应"
        else -> "No response yet"
    }
    
    val testFlagEvaluation: String get() = when (currentLocale) {
        "ru" -> "Тестирование оценки флага"
        "zh" -> "测试开关评估"
        else -> "Test flag evaluation"
    }
    
    val entityId: String get() = when (currentLocale) {
        "ru" -> "ID сущности"
        "zh" -> "实体 ID"
        else -> "Entity ID"
    }
    
    val entityContext: String get() = when (currentLocale) {
        "ru" -> "Контекст сущности"
        "zh" -> "实体上下文"
        else -> "Entity Context"
    }
    
    val evaluate: String get() = when (currentLocale) {
        "ru" -> "Оценить"
        "zh" -> "评估"
        else -> "Evaluate"
    }
    
    val result: String get() = when (currentLocale) {
        "ru" -> "Результат"
        "zh" -> "结果"
        else -> "Result"
    }
    
    val evaluationLogs: String get() = when (currentLocale) {
        "ru" -> "Логи оценки"
        "zh" -> "评估日志"
        else -> "Evaluation Logs"
    }
    
    // Flag History
    val changeHistory: String get() = when (currentLocale) {
        "ru" -> "История изменений"
        "zh" -> "变更历史"
        else -> "Change History"
    }
    
    val timestamp: String get() = when (currentLocale) {
        "ru" -> "Время"
        "zh" -> "时间"
        else -> "Timestamp"
    }
    
    val changes: String get() = when (currentLocale) {
        "ru" -> "Изменения"
        "zh" -> "变更"
        else -> "Changes"
    }
    
    val user: String get() = when (currentLocale) {
        "ru" -> "Пользователь"
        "zh" -> "用户"
        else -> "User"
    }
    
    val noHistory: String get() = when (currentLocale) {
        "ru" -> "История изменений недоступна"
        "zh" -> "暂无历史"
        else -> "No history available"
    }

    val flagHistory: String get() = when (currentLocale) {
        "ru" -> "История флага"
        "zh" -> "开关历史"
        else -> "Flag History"
    }

    val flagHistoryTooltipDescription: String get() = when (currentLocale) {
        "ru" -> "История флага показывает все изменения feature flag с течением времени. Каждый снимок (snapshot) — это состояние флага в конкретный момент."
        "zh" -> "开关历史显示功能开关随时间的全部变更。每个快照代表该开关在某一时刻的状态。"
        else -> "Flag History shows all changes made to a feature flag over time. Each snapshot represents the state of the flag at a specific point in time."
    }

    val flagHistoryTooltipDetails: String get() = when (currentLocale) {
        "ru" -> "Вы можете сравнить любые два снимка, чтобы увидеть, что изменилось. Полезно для аудита изменений, понимания rollout и отладки проблем."
        "zh" -> "可以比较任意两个快照，查看变更。适合审计变更、理解放量和排查问题。"
        else -> "You can compare any two snapshots to see what changed. This is useful for auditing changes, understanding rollouts, and debugging issues."
    }

    val snapshotId: String get() = when (currentLocale) {
        "ru" -> "ID снимка"
        "zh" -> "快照 ID"
        else -> "Snapshot ID"
    }

    val updatedByUpper: String get() = when (currentLocale) {
        "ru" -> "ОБНОВИЛ"
        "zh" -> "更新人"
        else -> "UPDATED BY"
    }

    val noChanges: String get() = when (currentLocale) {
        "ru" -> "Нет изменений"
        "zh" -> "无变更"
        else -> "No changes"
    }

    val editDistribution: String get() = when (currentLocale) {
        "ru" -> "Редактировать распределение"
        "zh" -> "编辑分流"
        else -> "Edit Distribution"
    }

    val saveDistribution: String get() = when (currentLocale) {
        "ru" -> "Сохранить распределение"
        "zh" -> "保存分流"
        else -> "Save Distribution"
    }

    val distributionsTooltipTitle: String get() = when (currentLocale) {
        "ru" -> "Распределения"
        "zh" -> "分流"
        else -> "Distributions"
    }

    val distributionsTooltipDescription: String get() = when (currentLocale) {
        "ru" -> "Распределения задают, как варианты назначаются сущностям внутри сегмента. Каждый вариант получает процент трафика. Сумма процентов должна быть ровно 100%."
        "zh" -> "分流定义分群中实体如何分配到变体。每个变体获得一定流量百分比，百分比之和必须正好为 100%。"
        else -> "Distributions define how variants are assigned to entities in a segment. Each variant gets a percentage of the traffic. Percentages must add up to exactly 100%."
    }

    val distributionsTooltipDetails: String get() = when (currentLocale) {
        "ru" -> "Например, сплит 50/50 означает, что половина сущностей получает вариант A, а половина — вариант B. Используется для A/B тестов и постепенных rollout."
        "zh" -> "例如 50/50 分流表示一半实体得到变体 A，一半得到变体 B。用于 A/B 测试和逐步放量。"
        else -> "For example, a 50/50 split means half the entities get variant A and half get variant B. This is used for A/B testing and gradual rollouts."
    }

    val constraintsTooltipTitle: String get() = when (currentLocale) {
        "ru" -> "Ограничения"
        "zh" -> "约束"
        else -> "Constraints"
    }

    val constraintsTooltipDescription: String get() = when (currentLocale) {
        "ru" -> "Ограничения задают правила таргетинга для сегментов. Они проверяют, соответствуют ли свойства сущности условиям. Только сущности, прошедшие все ограничения сегмента, получат варианты из этого сегмента."
        "zh" -> "约束定义分群的定向规则。它们检查实体属性是否满足条件。只有匹配该分群全部约束的实体，才会从该分群获得变体。"
        else -> "Constraints define targeting rules for segments. They check if an entity's properties match specific conditions. Only entities that match all constraints in a segment will be assigned variants from that segment."
    }

    val constraintsTooltipDetails: String get() = when (currentLocale) {
        "ru" -> "Операторы: EQ (равно), NEQ (не равно), GT/LT (больше/меньше), IN/NOT_IN (в списке), CONTAINS (подстрока), STARTS_WITH/ENDS_WITH (совпадение по началу/концу)."
        "zh" -> "运算符：EQ（等于）、NEQ（不等于）、GT/LT（大于/小于）、IN/NOT_IN（在列表中）、CONTAINS（字符串包含）、STARTS_WITH/ENDS_WITH（字符串匹配）。"
        else -> "Operators: EQ (equals), NEQ (not equals), GT/LT (greater/less than), IN/NOT_IN (in list), CONTAINS (string contains), STARTS_WITH/ENDS_WITH (string matching)."
    }

    val segmentEditorTitle: String get() = when (currentLocale) {
        "ru" -> "Сегменты"
        "zh" -> "分群"
        else -> "Segments"
    }

    val segmentsTooltipDescription: String get() = when (currentLocale) {
        "ru" -> "Сегменты группируют сущности, которые должны получать одинаковое назначение варианта. У каждого сегмента могут быть ограничения (правила таргетинга) и распределения (проценты вариантов)."
        "zh" -> "分群把应获得相同变体的实体归在一起。每个分群可以有约束（定向规则）和分流（变体百分比）。"
        else -> "Segments group entities that should receive the same variant assignment. Each segment can have constraints (targeting rules) and distributions (variant percentages)."
    }

    val segmentsTooltipDetails: String get() = when (currentLocale) {
        "ru" -> "Сегменты проверяются по порядку. Первый сегмент, чьи ограничения совпали с сущностью, определит назначенный вариант. Используйте rollout %, чтобы контролировать долю совпавших сущностей, которым назначается вариант."
        "zh" -> "分群按顺序评估。第一个约束匹配该实体的分群决定分配哪个变体。用放量百分比控制匹配实体中有多少会被分配。"
        else -> "Segments are evaluated in order. The first segment whose constraints match an entity will determine which variant is assigned. Use rollout percentage to control what portion of matching entities get assigned."
    }

    val editConstraint: String get() = when (currentLocale) {
        "ru" -> "Редактировать ограничение"
        "zh" -> "编辑约束"
        else -> "Edit Constraint"
    }

    val updateConstraint: String get() = when (currentLocale) {
        "ru" -> "Обновить ограничение"
        "zh" -> "更新约束"
        else -> "Update Constraint"
    }

    val createConstraint: String get() = when (currentLocale) {
        "ru" -> "Создать ограничение"
        "zh" -> "创建约束"
        else -> "Create Constraint"
    }

    val editSegment: String get() = when (currentLocale) {
        "ru" -> "Редактировать сегмент"
        "zh" -> "编辑分群"
        else -> "Edit Segment"
    }

    val updateSegment: String get() = when (currentLocale) {
        "ru" -> "Обновить сегмент"
        "zh" -> "更新分群"
        else -> "Update Segment"
    }

    val createSegment: String get() = when (currentLocale) {
        "ru" -> "Создать сегмент"
        "zh" -> "创建分群"
        else -> "Create Segment"
    }

    val searchSegmentsPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Поиск по флагу, описанию, ID…"
        "zh" -> "按开关、描述、ID 搜索…"
        else -> "Search by flag, description, ID…"
    }

    val noSegmentsMatchSearch: String get() = when (currentLocale) {
        "ru" -> "Нет сегментов по запросу"
        "zh" -> "没有分群符合搜索"
        else -> "No segments match your search"
    }

    val distributionsSavedSuccessfully: String get() = when (currentLocale) {
        "ru" -> "Распределения успешно сохранены!"
        "zh" -> "分流已保存！"
        else -> "Distributions saved successfully!"
    }
    
    // Errors
    val error: String get() = when (currentLocale) {
        "ru" -> "Ошибка"
        "zh" -> "错误"
        else -> "Error"
    }
    
    val failedToLoadFlags: String get() = when (currentLocale) {
        "ru" -> "Не удалось загрузить флаги"
        "zh" -> "加载开关失败"
        else -> "Failed to load flags"
    }

    val failedToLoadFlag: String get() = when (currentLocale) {
        "ru" -> "Не удалось загрузить флаг"
        "zh" -> "加载开关失败"
        else -> "Failed to load flag"
    }

    val failedToLoadDeletedFlags: String get() = when (currentLocale) {
        "ru" -> "Не удалось загрузить удаленные флаги"
        "zh" -> "加载已删除开关失败"
        else -> "Failed to load deleted flags"
    }

    val failedToRestoreFlag: String get() = when (currentLocale) {
        "ru" -> "Не удалось восстановить флаг"
        "zh" -> "恢复开关失败"
        else -> "Failed to restore flag"
    }

    val permanentDeleteFlag: String get() = when (currentLocale) {
        "ru" -> "Удалить навсегда"
        "zh" -> "永久删除"
        else -> "Permanent delete"
    }

    val confirmPermanentDeleteFlag: String get() = when (currentLocale) {
        "ru" -> "Удалить флаг навсегда? Это действие нельзя отменить."
        "zh" -> "永久删除此开关？此操作无法撤销。"
        else -> "Permanently delete this flag? This cannot be undone."
    }

    val failedToPermanentDeleteFlag: String get() = when (currentLocale) {
        "ru" -> "Не удалось удалить флаг навсегда"
        "zh" -> "永久删除开关失败"
        else -> "Failed to permanently delete flag"
    }

    val failedToCreateFlag: String get() = when (currentLocale) {
        "ru" -> "Не удалось создать флаг"
        "zh" -> "创建开关失败"
        else -> "Failed to create flag"
    }

    val constraintNotFound: String get() = when (currentLocale) {
        "ru" -> "Ограничение не найдено"
        "zh" -> "未找到约束"
        else -> "Constraint not found"
    }

    val failedToLoadConstraint: String get() = when (currentLocale) {
        "ru" -> "Не удалось загрузить ограничение"
        "zh" -> "加载约束失败"
        else -> "Failed to load constraint"
    }

    val failedToSaveConstraint: String get() = when (currentLocale) {
        "ru" -> "Не удалось сохранить ограничение"
        "zh" -> "保存约束失败"
        else -> "Failed to save constraint"
    }

    val segmentNotFound: String get() = when (currentLocale) {
        "ru" -> "Сегмент не найден"
        "zh" -> "未找到分群"
        else -> "Segment not found"
    }

    val failedToLoadSegment: String get() = when (currentLocale) {
        "ru" -> "Не удалось загрузить сегмент"
        "zh" -> "加载分群失败"
        else -> "Failed to load segment"
    }

    val failedToSaveSegment: String get() = when (currentLocale) {
        "ru" -> "Не удалось сохранить сегмент"
        "zh" -> "保存分群失败"
        else -> "Failed to save segment"
    }

    val failedToLoadDistributions: String get() = when (currentLocale) {
        "ru" -> "Не удалось загрузить распределения"
        "zh" -> "加载分流失败"
        else -> "Failed to load distributions"
    }

    val failedToSaveDistributions: String get() = when (currentLocale) {
        "ru" -> "Не удалось сохранить распределения"
        "zh" -> "保存分流失败"
        else -> "Failed to save distributions"
    }

    val failedToLoadFlagHistory: String get() = when (currentLocale) {
        "ru" -> "Не удалось загрузить историю флага"
        "zh" -> "加载开关历史失败"
        else -> "Failed to load flag history"
    }

    val descriptionIsRequired: String get() = when (currentLocale) {
        "ru" -> "Описание обязательно"
        "zh" -> "必须填写描述"
        else -> "Description is required"
    }

    val propertyAndValueAreRequired: String get() = when (currentLocale) {
        "ru" -> "Свойство и значение обязательны"
        "zh" -> "必须填写属性和值"
        else -> "Property and Value are required"
    }

    fun percentagesMustAddUpTo100(total: Int): String = when (currentLocale) {
        "ru" -> "Сумма процентов должна быть равна 100% (сейчас $total%)"
        "zh" -> "百分比之和必须为 100%（当前为 $total%）"
        else -> "Percentages must add up to 100% (currently at $total%)"
    }
    
    val failedToSave: String get() = when (currentLocale) {
        "ru" -> "Не удалось сохранить"
        "zh" -> "保存失败"
        else -> "Failed to save"
    }

    val failedToSaveFlag: String get() = when (currentLocale) {
        "ru" -> "Не удалось сохранить флаг"
        "zh" -> "保存开关失败"
        else -> "Failed to save flag"
    }

    val failedToUpdateFlag: String get() = when (currentLocale) {
        "ru" -> "Не удалось обновить флаг"
        "zh" -> "更新开关失败"
        else -> "Failed to update flag"
    }

    val failedToAddTag: String get() = when (currentLocale) {
        "ru" -> "Не удалось добавить тег"
        "zh" -> "添加标签失败"
        else -> "Failed to add tag"
    }

    val failedToRemoveTag: String get() = when (currentLocale) {
        "ru" -> "Не удалось удалить тег"
        "zh" -> "移除标签失败"
        else -> "Failed to remove tag"
    }

    val failedToCreateVariant: String get() = when (currentLocale) {
        "ru" -> "Не удалось создать вариант"
        "zh" -> "创建变体失败"
        else -> "Failed to create variant"
    }

    val failedToUpdateVariant: String get() = when (currentLocale) {
        "ru" -> "Не удалось обновить вариант"
        "zh" -> "更新变体失败"
        else -> "Failed to update variant"
    }

    fun confirmDeleteVariant(variantId: Int, variantKey: String): String = when (currentLocale) {
        "ru" -> "Вы уверены, что хотите удалить вариант #$variantId [$variantKey]?"
        "zh" -> "确定删除变体 #$variantId [$variantKey]？"
        else -> "Are you sure you want to delete variant #$variantId [$variantKey]?"
    }

    val failedToDeleteVariant: String get() = when (currentLocale) {
        "ru" -> "Не удалось удалить вариант"
        "zh" -> "删除变体失败"
        else -> "Failed to delete variant"
    }

    val failedToReorderSegments: String get() = when (currentLocale) {
        "ru" -> "Не удалось изменить порядок сегментов"
        "zh" -> "调整分群顺序失败"
        else -> "Failed to reorder segments"
    }

    val failedToCreateSegment: String get() = when (currentLocale) {
        "ru" -> "Не удалось создать сегмент"
        "zh" -> "创建分群失败"
        else -> "Failed to create segment"
    }

    val failedToDuplicateSegment: String get() = when (currentLocale) {
        "ru" -> "Не удалось дублировать сегмент"
        "zh" -> "复制分群失败"
        else -> "Failed to duplicate segment"
    }
    val failedToDeleteSegment: String get() = when (currentLocale) {
        "ru" -> "Не удалось удалить сегмент"
        "zh" -> "删除分群失败"
        else -> "Failed to delete segment"
    }

    val confirmDeleteSegment: String get() = when (currentLocale) {
        "ru" -> "Вы уверены, что хотите удалить этот сегмент?"
        "zh" -> "确定删除此分群？"
        else -> "Are you sure you want to delete this segment?"
    }

    val failedToCreateConstraint: String get() = when (currentLocale) {
        "ru" -> "Не удалось создать ограничение"
        "zh" -> "创建约束失败"
        else -> "Failed to create constraint"
    }

    val failedToDeleteConstraint: String get() = when (currentLocale) {
        "ru" -> "Не удалось удалить ограничение"
        "zh" -> "删除约束失败"
        else -> "Failed to delete constraint"
    }

    val confirmDeleteConstraint: String get() = when (currentLocale) {
        "ru" -> "Вы уверены, что хотите удалить это ограничение?"
        "zh" -> "确定删除此约束？"
        else -> "Are you sure you want to delete this constraint?"
    }

    val enterOrSelectEntityTypePlaceholder: String get() = when (currentLocale) {
        "ru" -> "Введите или выберите тип сущности"
        "zh" -> "输入或选择实体类型"
        else -> "Enter or select entity type"
    }

    val enterVariantKeyPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Введите ключ варианта..."
        "zh" -> "输入变体 key..."
        else -> "Enter variant key..."
    }

    val enterSegmentDescriptionPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Введите описание сегмента"
        "zh" -> "输入分群描述"
        else -> "Enter segment description"
    }

    val propertyPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Свойство"
        "zh" -> "属性"
        else -> "Property"
    }

    val valuePlaceholder: String get() = when (currentLocale) {
        "ru" -> "Значение"
        "zh" -> "值"
        else -> "Value"
    }

    val flagKeyPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Ключ флага"
        "zh" -> "开关 key"
        else -> "Flag key"
    }

    val flagDescriptionPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Описание флага"
        "zh" -> "开关描述"
        else -> "Flag description"
    }

    val variantId: String get() = when (currentLocale) {
        "ru" -> "ID варианта"
        "zh" -> "变体 ID"
        else -> "Variant ID"
    }

    val segmentId: String get() = when (currentLocale) {
        "ru" -> "ID сегмента"
        "zh" -> "分群 ID"
        else -> "Segment ID"
    }
    
    val flagNotFound: String get() = when (currentLocale) {
        "ru" -> "Флаг не найден"
        "zh" -> "未找到开关"
        else -> "Flag not found"
    }
    
    // Success messages
    val flagCreated: String get() = when (currentLocale) {
        "ru" -> "Флаг создан успешно"
        "zh" -> "开关已创建"
        else -> "Flag created successfully"
    }
    
    val flagUpdated: String get() = when (currentLocale) {
        "ru" -> "Флаг обновлен успешно"
        "zh" -> "开关已更新"
        else -> "Flag updated successfully"
    }
    
    val flagDeleted: String get() = when (currentLocale) {
        "ru" -> "Флаг удален успешно"
        "zh" -> "开关已删除"
        else -> "Flag deleted successfully"
    }
    
    val flagRestored: String get() = when (currentLocale) {
        "ru" -> "Флаг восстановлен успешно"
        "zh" -> "开关已恢复"
        else -> "Flag restored successfully"
    }
    
    // Settings
    val settingsTitle: String get() = when (currentLocale) {
        "ru" -> "Настройки"
        "zh" -> "设置"
        else -> "Settings"
    }
    val settingsSubtitle: String get() = when (currentLocale) {
        "ru" -> "Настройки Flagent и интеграции"
        "zh" -> "配置 Flagent 设置与集成"
        else -> "Configure Flagent settings and integrations"
    }
    val generalTab: String get() = when (currentLocale) {
        "ru" -> "Общие"
        "zh" -> "常规"
        else -> "General"
    }
    val multiTenancyTab: String get() = when (currentLocale) {
        "ru" -> "Мультитенантность"
        "zh" -> "多租户"
        else -> "Multi-Tenancy"
    }
    val manageTenantsLink: String get() = when (currentLocale) {
        "ru" -> "Управление тенантами"
        "zh" -> "管理租户"
        else -> "Manage Tenants"
    }
    val ssoProvidersTab: String get() = when (currentLocale) {
        "ru" -> "SSO провайдеры"
        "zh" -> "SSO 提供方"
        else -> "SSO Providers"
    }
    val slackTab: String get() = when (currentLocale) {
        "ru" -> "Slack"
        "zh" -> "Slack"
        else -> "Slack"
    }
    val auditLogsTab: String get() = when (currentLocale) {
        "ru" -> "Аудит"
        "zh" -> "审计"
        else -> "Audit"
    }
    val auditLogsDescription: String get() = when (currentLocale) {
        "ru" -> "Журнал изменений: кто включил или создал флаг, и когда."
        "zh" -> "变更记录：谁启用或创建了开关，以及时间。"
        else -> "Change log: who enabled or created a flag, and when."
    }
    val auditActor: String get() = when (currentLocale) {
        "ru" -> "Кто"
        "zh" -> "操作者"
        else -> "Actor"
    }
    val auditAction: String get() = when (currentLocale) {
        "ru" -> "Действие"
        "zh" -> "操作"
        else -> "Action"
    }
    val auditResource: String get() = when (currentLocale) {
        "ru" -> "Ресурс"
        "zh" -> "资源"
        else -> "Resource"
    }
    val auditStart: String get() = when (currentLocale) {
        "ru" -> "С"
        "zh" -> "开始"
        else -> "From"
    }
    val auditEnd: String get() = when (currentLocale) {
        "ru" -> "По"
        "zh" -> "结束"
        else -> "To"
    }
    val auditApplyFilters: String get() = when (currentLocale) {
        "ru" -> "Применить"
        "zh" -> "应用"
        else -> "Apply"
    }
    val auditLogsEmpty: String get() = when (currentLocale) {
        "ru" -> "Записей аудита пока нет. Включите или создайте флаг — событие появится здесь."
        "zh" -> "暂无审计记录。启用或创建开关后，事件会出现在这里。"
        else -> "No audit records yet. Enable or create a flag and the event will show up here."
    }
    val auditTime: String get() = when (currentLocale) {
        "ru" -> "Время"
        "zh" -> "时间"
        else -> "Time"
    }
    val auditDetails: String get() = when (currentLocale) {
        "ru" -> "Детали"
        "zh" -> "详情"
        else -> "Details"
    }
    fun auditLogsCount(shown: Int, total: Int): String = when (currentLocale) {
        "ru" -> "Показано $shown из $total"
        "zh" -> "显示 $shown / $total"
        else -> "Showing $shown of $total"
    }
    val auditExportJson: String get() = when (currentLocale) {
        "ru" -> "JSON"
        "zh" -> "JSON"
        else -> "JSON"
    }
    val auditExportCsv: String get() = when (currentLocale) {
        "ru" -> "CSV"
        "zh" -> "CSV"
        else -> "CSV"
    }
    val firebaseTab: String get() = when (currentLocale) {
        "ru" -> "Firebase"
        "zh" -> "Firebase"
        else -> "Firebase"
    }
    val billingTab: String get() = when (currentLocale) {
        "ru" -> "Биллинг"
        "zh" -> "账单"
        else -> "Billing"
    }
    val generalSettings: String get() = when (currentLocale) {
        "ru" -> "Общие настройки"
        "zh" -> "常规设置"
        else -> "General Settings"
    }
    val apiBaseUrl: String get() = when (currentLocale) {
        "ru" -> "API Base URL"
        "zh" -> "API 基础 URL"
        else -> "API Base URL"
    }
    val apiBaseUrlDesc: String get() = when (currentLocale) {
        "ru" -> "Базовый URL API Flagent"
        "zh" -> "Flagent API 的基础 URL"
        else -> "Base URL for Flagent API"
    }
    val debugMode: String get() = when (currentLocale) {
        "ru" -> "Режим отладки"
        "zh" -> "调试模式"
        else -> "Debug Mode"
    }
    val debugModeDesc: String get() = when (currentLocale) {
        "ru" -> "Подробные логи в консоли браузера"
        "zh" -> "在浏览器控制台启用详细日志"
        else -> "Enable verbose logging in browser console"
    }
    val apiTimeout: String get() = when (currentLocale) {
        "ru" -> "Таймаут API"
        "zh" -> "API 超时"
        else -> "API Timeout"
    }
    val apiTimeoutDesc: String get() = when (currentLocale) {
        "ru" -> "Таймаут запроса в миллисекундах"
        "zh" -> "请求超时（毫秒）"
        else -> "Request timeout in milliseconds"
    }
    val enabledFeatures: String get() = when (currentLocale) {
        "ru" -> "Включённые функции"
        "zh" -> "已启用功能"
        else -> "Enabled Features"
    }
    val languageLabel: String get() = when (currentLocale) {
        "ru" -> "Язык интерфейса"
        "zh" -> "界面语言"
        else -> "Interface language"
    }
    val languageDescription: String get() = when (currentLocale) {
        "ru" -> "Выберите язык UI. Настройка сохраняется в этом браузере."
        "zh" -> "选择界面语言。设置保存在此浏览器中。"
        else -> "Choose UI language. This setting is stored in this browser."
    }
    val languageRu: String get() = when (currentLocale) {
        "ru" -> "Русский"
        "zh" -> "俄语"
        else -> "Russian"
    }
    val languageEn: String get() = when (currentLocale) {
        "ru" -> "Английский"
        "zh" -> "英语"
        else -> "English"
    }
    val languageZh: String get() = when (currentLocale) {
        "ru" -> "Китайский"
        "zh" -> "中文"
        else -> "Chinese"
    }
    val mcpSectionTitle: String get() = when (currentLocale) {
        "ru" -> "MCP (AI-ассистенты)"
        "zh" -> "MCP（AI 助手）"
        else -> "MCP (AI Assistants)"
    }
    val mcpSectionDescription: String get() = when (currentLocale) {
        "ru" -> "Подключите Cursor, Claude или другой MCP-клиент к этому URL для управления флагами через AI."
        "zh" -> "将 Cursor、Claude 或其他 MCP 客户端连到此 URL，通过 AI 管理开关。"
        else -> "Connect Cursor, Claude, or another MCP client to this URL to manage flags via AI."
    }
    val mcpCopyUrl: String get() = when (currentLocale) {
        "ru" -> "Копировать URL"
        "zh" -> "复制 URL"
        else -> "Copy URL"
    }
    val mcpDocsLinkText: String get() = when (currentLocale) {
        "ru" -> "Документация MCP"
        "zh" -> "MCP 文档"
        else -> "MCP documentation"
    }

    // Firebase settings
    val firebaseSettingsTitle: String get() = when (currentLocale) {
        "ru" -> "Интеграция Firebase"
        "zh" -> "Firebase 集成"
        else -> "Firebase integration"
    }
    val firebaseSettingsDescription: String get() = when (currentLocale) {
        "ru" -> "Здесь отображается статус интеграции с Firebase Remote Config и Firebase Analytics. Настройки задаются через переменные окружения бэкенда."
        "zh" -> "显示 Firebase Remote Config 和 Firebase Analytics 集成状态。配置由后端环境变量管理。"
        else -> "Shows status of Firebase Remote Config and Firebase Analytics integration. Configuration is managed via backend environment variables."
    }
    val firebaseRcTitle: String get() = when (currentLocale) {
        "ru" -> "Firebase Remote Config sync"
        "zh" -> "Firebase Remote Config 同步"
        else -> "Firebase Remote Config sync"
    }
    val firebaseRcDescription: String get() = when (currentLocale) {
        "ru" -> "Синхронит флаги Flagent в Firebase Remote Config, чтобы мобильные клиенты могли продолжать читать конфигурацию из Firebase."
        "zh" -> "将 Flagent 开关同步到 Firebase Remote Config，移动端可继续从 Firebase 读取配置。"
        else -> "Syncs Flagent flags to Firebase Remote Config so mobile clients can keep reading configuration from Firebase."
    }
    val firebaseAnalyticsTitle: String get() = when (currentLocale) {
        "ru" -> "Firebase Analytics (GA4)"
        "zh" -> "Firebase Analytics（GA4）"
        else -> "Firebase Analytics (GA4)"
    }
    val firebaseAnalyticsDescription: String get() = when (currentLocale) {
        "ru" -> "Отправляет события evaluation в GA4/Firebase Analytics по Measurement Protocol."
        "zh" -> "通过 Measurement Protocol 将评估事件发送到 GA4/Firebase Analytics。"
        else -> "Sends evaluation events to GA4/Firebase Analytics via Measurement Protocol."
    }
    val firebaseProjectIdLabel: String get() = when (currentLocale) {
        "ru" -> "Firebase project ID:"
        "zh" -> "Firebase 项目 ID："
        else -> "Firebase project ID:"
    }
    val firebaseRcSyncIntervalLabel: String get() = when (currentLocale) {
        "ru" -> "Интервал синка:"
        "zh" -> "同步间隔："
        else -> "Sync interval:"
    }
    val firebaseRcPrefixLabel: String get() = when (currentLocale) {
        "ru" -> "Префикс параметров:"
        "zh" -> "参数前缀："
        else -> "Parameter prefix:"
    }
    val firebaseRcCredentialsLabel: String get() = when (currentLocale) {
        "ru" -> "Credentials:"
        "zh" -> "凭据："
        else -> "Credentials:"
    }
    val firebaseMeasurementIdLabel: String get() = when (currentLocale) {
        "ru" -> "Measurement ID:"
        "zh" -> "Measurement ID："
        else -> "Measurement ID:"
    }
    val firebaseApiSecretLabel: String get() = when (currentLocale) {
        "ru" -> "API Secret:"
        "zh" -> "API Secret："
        else -> "API Secret:"
    }
    val configPresent: String get() = when (currentLocale) {
        "ru" -> "сконфигурировано"
        "zh" -> "已配置"
        else -> "configured"
    }
    val configMissing: String get() = when (currentLocale) {
        "ru" -> "не задано"
        "zh" -> "未设置"
        else -> "not set"
    }
    val firebaseConfigSectionTitle: String get() = when (currentLocale) {
        "ru" -> "Настройка через переменные окружения"
        "zh" -> "通过环境变量配置"
        else -> "Configuration via environment variables"
    }
    val firebaseConfigSectionDescription: String get() = when (currentLocale) {
        "ru" -> "Изменить интеграцию Firebase можно только через переменные окружения бэкенда. Этот экран показывает текущий статус."
        "zh" -> "Firebase 集成只能通过后端环境变量配置。此页面显示当前状态。"
        else -> "Firebase integration is configured only via backend environment variables. This screen shows the current status."
    }
    val firebaseDocsLinkText: String get() = when (currentLocale) {
        "ru" -> "Документация по интеграции Firebase"
        "zh" -> "Firebase 集成文档"
        else -> "Firebase integration docs"
    }
    val billingTitle: String get() = when (currentLocale) {
        "ru" -> "Биллинг и подписка"
        "zh" -> "账单与订阅"
        else -> "Billing & Subscription"
    }
    val billingSubtitle: String get() = when (currentLocale) {
        "ru" -> "Управление подпиской и оплатой через Stripe"
        "zh" -> "通过 Stripe 管理订阅和账单信息"
        else -> "Manage your subscription and billing information via Stripe"
    }
    val openBillingPortal: String get() = when (currentLocale) {
        "ru" -> "Открыть портал биллинга"
        "zh" -> "打开账单门户"
        else -> "Open Billing Portal"
    }
    val noActiveSubscription: String get() = when (currentLocale) {
        "ru" -> "Нет активной подписки. Войдите с тенантом для управления биллингом или используйте Stripe Checkout с price ID для апгрейда."
        "zh" -> "没有有效订阅。请用租户账号登录以管理账单，或使用带 price ID 的 Stripe Checkout 升级。"
        else -> "No active subscription. Sign in with a tenant account to manage billing, or use Stripe Checkout with a price ID to upgrade."
    }
    val plan: String get() = when (currentLocale) {
        "ru" -> "План"
        "zh" -> "套餐"
        else -> "Plan"
    }
    val currentPeriod: String get() = when (currentLocale) {
        "ru" -> "Текущий период"
        "zh" -> "当前周期"
        else -> "Current period"
    }
    val cancelsAtPeriodEnd: String get() = when (currentLocale) {
        "ru" -> "Отмена в конце периода"
        "zh" -> "周期结束时取消"
        else -> "Cancels at period end"
    }
    val ssoTitle: String get() = when (currentLocale) {
        "ru" -> "SSO провайдеры"
        "zh" -> "SSO 提供方"
        else -> "SSO Providers"
    }
    val ssoSubtitle: String get() = when (currentLocale) {
        "ru" -> "Настройка Single Sign-On для аутентификации"
        "zh" -> "配置用于用户认证的单点登录提供方"
        else -> "Configure Single Sign-On providers for user authentication"
    }
    val noSsoProviders: String get() = when (currentLocale) {
        "ru" -> "Нет настроенных SSO провайдеров. Добавьте провайдера через API или конфиг бэкенда."
        "zh" -> "尚未配置 SSO 提供方。请通过 API 或后端配置添加。"
        else -> "No SSO providers configured. Add a provider via API or backend config."
    }
    val slackTitle: String get() = when (currentLocale) {
        "ru" -> "Интеграция Slack"
        "zh" -> "Slack 集成"
        else -> "Slack Integration"
    }
    val slackSubtitle: String get() = when (currentLocale) {
        "ru" -> "Webhook и канал настраиваются на сервере (FLAGENT_SLACK_*). Здесь можно проверить статус и отправить тестовое уведомление."
        "zh" -> "Webhook 和频道在服务器上配置（FLAGENT_SLACK_*）。这里可以查看状态并发送测试通知。"
        else -> "Webhook and channel are configured on the server (FLAGENT_SLACK_*). Here you can check status and send a test notification."
    }
    val sendTestNotification: String get() = when (currentLocale) {
        "ru" -> "Отправить тестовое уведомление"
        "zh" -> "发送测试通知"
        else -> "Send test notification"
    }
    val slackConfigured: String get() = when (currentLocale) {
        "ru" -> "Slack настроен"
        "zh" -> "Slack 已配置"
        else -> "Slack is configured"
    }
    val slackNotConfigured: String get() = when (currentLocale) {
        "ru" -> "Slack не настроен"
        "zh" -> "Slack 未配置"
        else -> "Slack is not configured"
    }
    val sending: String get() = when (currentLocale) {
        "ru" -> "Отправка..."
        "zh" -> "正在发送..."
        else -> "Sending..."
    }
    val billingErrorHint: String get() = when (currentLocale) {
        "ru" -> "Убедитесь, что бэкенд запущен и Stripe настроен."
        "zh" -> "请确认后端已运行且已配置 Stripe。"
        else -> "Ensure backend is running and Stripe is configured."
    }
    val billingHint404: String get() = when (currentLocale) {
        "ru" -> "Биллинг не настроен на бэкенде (404)."
        "zh" -> "后端未配置账单（404）。"
        else -> "Billing is not configured on the backend (404)."
    }
    val billingHint502: String get() = when (currentLocale) {
        "ru" -> "Stripe временно недоступен (502/503). Попробуйте позже."
        "zh" -> "Stripe 暂时不可用（502/503）。请稍后重试。"
        else -> "Stripe is temporarily unavailable (502/503). Try again later."
    }
    val ssoErrorHint: String get() = when (currentLocale) {
        "ru" -> "Провайдеры SSO настраиваются на бэкенде или через API."
        "zh" -> "SSO 提供方在后端或通过 API 配置。"
        else -> "SSO providers are configured on the backend or via API."
    }
    val ssoHint404: String get() = when (currentLocale) {
        "ru" -> "SSO не настроен на бэкенде (404)."
        "zh" -> "后端未配置 SSO（404）。"
        else -> "SSO is not configured on the backend (404)."
    }
    val ssoHint502: String get() = when (currentLocale) {
        "ru" -> "Сервис SSO временно недоступен (502/503). Попробуйте позже."
        "zh" -> "SSO 服务暂时不可用（502/503）。请稍后重试。"
        else -> "SSO service is temporarily unavailable (502/503). Try again later."
    }
    val settingsIntroHint: String get() = when (currentLocale) {
        "ru" -> "Общие настройки, SSO, Slack, роли и журнал аудита."
        "zh" -> "常规设置、SSO、Slack、角色和审计。"
        else -> "General settings, SSO, Slack, roles, and audit."
    }
    val flagsListKeyHint: String get() = when (currentLocale) {
        "ru" -> "Подсказка: ключ флага используется в коде для evaluation."
        "zh" -> "提示：代码里用开关 key 做评估。"
        else -> "Tip: the flag key is used in code for evaluation."
    }

    // Experiments (A/B)
    val experimentsTitle: String get() = when (currentLocale) {
        "ru" -> "Эксперименты (A/B)"
        "zh" -> "实验（A/B）"
        else -> "Experiments (A/B)"
    }
    val experimentsSubtitle: String get() = when (currentLocale) {
        "ru" -> "Флаги с двумя и более вариантами для A/B тестов и постепенного rollout"
        "zh" -> "带两个及以上变体、用于 A/B 测试和逐步放量的开关"
        else -> "Flags with two or more variants for A/B testing and gradual rollout"
    }
    val segmentsTitle: String get() = when (currentLocale) {
        "ru" -> "Сегменты"
        "zh" -> "分群"
        else -> "Segments"
    }
    val segmentsSubtitle: String get() = when (currentLocale) {
        "ru" -> "Группы сущностей с правилами таргетинга и распределением вариантов по флагам"
        "zh" -> "按开关配置定向规则和变体分流的实体组"
        else -> "Entity groups with targeting rules and variant distribution per flag"
    }
    val noExperiments: String get() = when (currentLocale) {
        "ru" -> "Нет экспериментов"
        "zh" -> "没有实验"
        else -> "No experiments"
    }
    val noExperimentsHint: String get() = when (currentLocale) {
        "ru" -> "Создайте флаг с несколькими вариантами и распределениями, чтобы он появился здесь"
        "zh" -> "创建带多个变体和分流的开关后，会显示在这里"
        else -> "Create a flag with multiple variants and distributions to see it here"
    }
    val viewFlags: String get() = when (currentLocale) {
        "ru" -> "К списку флагов"
        "zh" -> "查看开关"
        else -> "View Flags"
    }
    val viewMetrics: String get() = when (currentLocale) {
        "ru" -> "Метрики"
        "zh" -> "查看指标"
        else -> "View Metrics"
    }

    // Analytics
    val analyticsTitle: String get() = when (currentLocale) {
        "ru" -> "Аналитика"
        "zh" -> "分析"
        else -> "Analytics"
    }
    val analyticsSubtitle: String get() = when (currentLocale) {
        "ru" -> "Метрики по флагам. Выберите флаг для просмотра графиков и агрегатов"
        "zh" -> "按开关查看指标。选择一个开关以查看图表和汇总"
        else -> "Per-flag metrics. Select a flag to view charts and aggregations"
    }

    val backToAnalytics: String get() = when (currentLocale) {
        "ru" -> "← Назад к аналитике"
        "zh" -> "← 返回分析"
        else -> "← Back to Analytics"
    }

    val backToCrash: String get() = when (currentLocale) {
        "ru" -> "← Назад к Crash"
        "zh" -> "← 返回崩溃"
        else -> "← Back to Crash"
    }

    // Deployment mode / Plan (Settings)
    val deploymentModeLabel: String get() = when (currentLocale) {
        "ru" -> "Режим развёртывания"
        "zh" -> "部署模式"
        else -> "Deployment Mode"
    }
    val selfHostedOpenSource: String get() = when (currentLocale) {
        "ru" -> "Self-hosted Open Source"
        "zh" -> "自托管开源版"
        else -> "Self-hosted Open Source"
    }
    val selfHostedEnterprise: String get() = when (currentLocale) {
        "ru" -> "Self-hosted Enterprise"
        "zh" -> "自托管企业版"
        else -> "Self-hosted Enterprise"
    }
    val saasEnterprise: String get() = when (currentLocale) {
        "ru" -> "SaaS Enterprise"
        "zh" -> "SaaS 企业版"
        else -> "SaaS Enterprise"
    }
    val saasLowPrice: String get() = when (currentLocale) {
        "ru" -> "SaaS Low-price"
        "zh" -> "SaaS 低价版"
        else -> "SaaS Low-price"
    }
    val quickAccess: String get() = when (currentLocale) {
        "ru" -> "Быстрый доступ"
        "zh" -> "快捷入口"
        else -> "Quick Access"
    }

    val commandBarPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Поиск флагов, навигация..."
        "zh" -> "搜索开关、跳转..."
        else -> "Search flags, navigate..."
    }

    val commandBarNoResults: String get() = when (currentLocale) {
        "ru" -> "Ничего не найдено"
        "zh" -> "未找到结果"
        else -> "No results found"
    }
    val dashboardOverview: String get() = when (currentLocale) {
        "ru" -> "Обзор флагов и статуса системы"
        "zh" -> "功能开关与系统状态概览"
        else -> "Overview of your feature flags and system status"
    }
    val evaluationsOverTime: String get() = when (currentLocale) {
        "ru" -> "Оценки за период"
        "zh" -> "评估随时间变化"
        else -> "Evaluations over time"
    }
    val totalEvaluationsLabel: String get() = when (currentLocale) {
        "ru" -> "Всего оценок"
        "zh" -> "评估总数"
        else -> "Total evaluations"
    }
    val uniqueFlagsLabel: String get() = when (currentLocale) {
        "ru" -> "Уникальных флагов"
        "zh" -> "不重复开关"
        else -> "Unique flags"
    }
    val byFlagsTab: String get() = when (currentLocale) {
        "ru" -> "По флагам"
        "zh" -> "按开关"
        else -> "By flags"
    }
    val totalEventsLabel: String get() = when (currentLocale) {
        "ru" -> "Всего событий"
        "zh" -> "事件总数"
        else -> "Total events"
    }
    val uniqueUsersLabel: String get() = when (currentLocale) {
        "ru" -> "Уникальных пользователей"
        "zh" -> "不重复用户"
        else -> "Unique users"
    }
    val overviewTab: String get() = when (currentLocale) {
        "ru" -> "Обзор"
        "zh" -> "概览"
        else -> "Overview"
    }
    val eventsTab: String get() = when (currentLocale) {
        "ru" -> "События"
        "zh" -> "事件"
        else -> "Events"
    }
    val eventsOverTime: String get() = when (currentLocale) {
        "ru" -> "События за период"
        "zh" -> "事件随时间变化"
        else -> "Events over time"
    }
    val topFlagsByEvaluations: String get() = when (currentLocale) {
        "ru" -> "Топ флагов по оценкам"
        "zh" -> "按评估次数排列的开关"
        else -> "Top flags by evaluations"
    }
    val noMetricsData: String get() = when (currentLocale) {
        "ru" -> "Нет данных метрик за выбранный период"
        "zh" -> "所选周期没有指标数据"
        else -> "No metrics data for the selected period"
    }
    /** Hint when Overview (evaluation metrics) is empty; events are on Events tab */
    val analyticsOverviewEmptyHint: String get() = when (currentLocale) {
        "ru" -> "Здесь — метрики по оценкам флагов (evaluations). События (first_open, screen_view) — на вкладке «События»."
        "zh" -> "此标签显示评估指标。事件分析（first_open、screen_view）请打开事件标签。"
        else -> "This tab shows evaluation metrics. For event analytics (first_open, screen_view) open the Events tab."
    }
    val switchToEventsTab: String get() = when (currentLocale) {
        "ru" -> "Перейти к событиям"
        "zh" -> "前往事件"
        else -> "Go to Events"
    }
    val metricsUnavailable: String get() = when (currentLocale) {
        "ru" -> "Метрики временно недоступны"
        "zh" -> "指标暂时不可用"
        else -> "Metrics temporarily unavailable"
    }
    val activityTimeline: String get() = when (currentLocale) {
        "ru" -> "Хронология изменений"
        "zh" -> "活动时间线"
        else -> "Activity Timeline"
    }
    val recentlyUpdatedFlags: String get() = when (currentLocale) {
        "ru" -> "Недавно изменённые флаги"
        "zh" -> "最近更新的开关"
        else -> "Recently updated flags"
    }
    val topFlags: String get() = when (currentLocale) {
        "ru" -> "Топ флагов"
        "zh" -> "热门开关"
        else -> "Top Flags"
    }
    val healthStatus: String get() = when (currentLocale) {
        "ru" -> "Статус системы"
        "zh" -> "健康状态"
        else -> "Health Status"
    }
    val healthStatusOk: String get() = when (currentLocale) {
        "ru" -> "Система работает нормально"
        "zh" -> "系统正常"
        else -> "System operational"
    }
    val healthNoEvaluations: String get() = when (currentLocale) {
        "ru" -> "Нет обращений к API за период"
        "zh" -> "该周期内没有 API 调用"
        else -> "No API calls in period"
    }
    fun healthAnomaliesCount(n: Int): String = when (currentLocale) {
        "ru" -> "Есть $n аномалий"
        "zh" -> "$n 个异常"
        else -> "$n anomalies"
    }
    fun dataUpdatedMinutesAgo(min: Int): String = when (currentLocale) {
        "ru" -> "Данные обновлены $min мин назад"
        "zh" -> "数据于 $min 分钟前更新"
        else -> "Data updated $min min ago"
    }
    fun dashboardTenantLabel(tenantName: String): String = when (currentLocale) {
        "ru" -> "Тенант: $tenantName"
        "zh" -> "租户：$tenantName"
        else -> "Tenant: $tenantName"
    }
    fun crashesInPeriod(count: Int, periodLabel: String): String = when (currentLocale) {
        "ru" -> "$count крашей за $periodLabel"
        "zh" -> "$periodLabel 内 $count 次崩溃"
        else -> "$count crashes in $periodLabel"
    }
    val openCrashDashboard: String get() = when (currentLocale) {
        "ru" -> "Открыть Краши"
        "zh" -> "打开崩溃"
        else -> "Open Crash"
    }
    val flagActivityOverPeriod: String get() = when (currentLocale) {
        "ru" -> "Активность флагов за период"
        "zh" -> "周期内开关活动"
        else -> "Flag activity over period"
    }
    val statusDistribution: String get() = when (currentLocale) {
        "ru" -> "Распределение по статусам"
        "zh" -> "状态分布"
        else -> "Status distribution"
    }
    val evaluationsTrend: String get() = when (currentLocale) {
        "ru" -> "Тренд оценок"
        "zh" -> "评估趋势"
        else -> "Evaluations trend"
    }
    val today: String get() = when (currentLocale) {
        "ru" -> "Сегодня"
        "zh" -> "今天"
        else -> "Today"
    }
    val week: String get() = when (currentLocale) {
        "ru" -> "Неделя"
        "zh" -> "周"
        else -> "Week"
    }
    val period1h: String get() = when (currentLocale) {
        "ru" -> "1 ч"
        "zh" -> "1小时"
        else -> "1h"
    }
    val period24h: String get() = when (currentLocale) {
        "ru" -> "24 ч"
        "zh" -> "24小时"
        else -> "24h"
    }
    val period7d: String get() = when (currentLocale) {
        "ru" -> "7 дн."
        "zh" -> "7天"
        else -> "7d"
    }
    val month: String get() = when (currentLocale) {
        "ru" -> "Месяц"
        "zh" -> "月"
        else -> "Month"
    }
    val exportCsv: String get() = when (currentLocale) {
        "ru" -> "Экспорт CSV"
        "zh" -> "导出 CSV"
        else -> "Export CSV"
    }
    val exportJson: String get() = when (currentLocale) {
        "ru" -> "Экспорт JSON"
        "zh" -> "导出 JSON"
        else -> "Export JSON"
    }
    val compareWithPreviousPeriod: String get() = when (currentLocale) {
        "ru" -> "Сравнить с предыдущим периодом"
        "zh" -> "与上一周期对比"
        else -> "Compare with previous period"
    }
    val evaluations: String get() = when (currentLocale) {
        "ru" -> "оценок"
        "zh" -> "次评估"
        else -> "evaluations"
    }
    val crashReportsCount: String get() = when (currentLocale) {
        "ru" -> "Отчётов о крашах"
        "zh" -> "崩溃报告"
        else -> "Crash reports"
    }
    val filterByTime: String get() = when (currentLocale) {
        "ru" -> "Период"
        "zh" -> "时间范围"
        else -> "Time range"
    }
    val stackTrace: String get() = when (currentLocale) {
        "ru" -> "Стек вызовов"
        "zh" -> "堆栈"
        else -> "Stack trace"
    }
    val groupByType: String get() = when (currentLocale) {
        "ru" -> "Группировать по типу"
        "zh" -> "按类型分组"
        else -> "Group by type"
    }
    val noMessage: String get() = when (currentLocale) {
        "ru" -> "Нет сообщения"
        "zh" -> "无消息"
        else -> "No message"
    }
    val other: String get() = when (currentLocale) {
        "ru" -> "Другое"
        "zh" -> "其他"
        else -> "Other"
    }
    val activeFlags: String get() = when (currentLocale) {
        "ru" -> "Активные флаги"
        "zh" -> "启用中的开关"
        else -> "Active flags"
    }

    val moreOftenWithFlags: String get() = when (currentLocale) {
        "ru" -> "Чаще при включённых флагах"
        "zh" -> "这些开关启用时更常见"
        else -> "More often with these flags enabled"
    }

    val disableFlag: String get() = when (currentLocale) {
        "ru" -> "Выключить флаг"
        "zh" -> "关闭开关"
        else -> "Disable flag"
    }
    val cardsView: String get() = when (currentLocale) {
        "ru" -> "Карточки"
        "zh" -> "卡片"
        else -> "Cards"
    }
    val tableView: String get() = when (currentLocale) {
        "ru" -> "Таблица"
        "zh" -> "表格"
        else -> "Table"
    }
    val experimentsCount: String get() = when (currentLocale) {
        "ru" -> "экспериментов"
        "zh" -> "个实验"
        else -> "experiments"
    }
    val noExperimentsMatchFilter: String get() = when (currentLocale) {
        "ru" -> "Нет экспериментов по выбранному фильтру"
        "zh" -> "没有实验符合当前筛选"
        else -> "No experiments match the selected filter"
    }
    val noExperimentsChangeFilterHint: String get() = when (currentLocale) {
        "ru" -> "Выберите другой фильтр выше (Все / Включённые / Выключенные)"
        "zh" -> "请在上方选择其他筛选（全部 / 已启用 / 已关闭）"
        else -> "Select a different filter above (All / Enabled / Disabled)"
    }
    val searchExperimentsPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Поиск по ключу или описанию…"
        "zh" -> "按 key 或描述搜索…"
        else -> "Search by key or description…"
    }
    val filterAll: String get() = when (currentLocale) {
        "ru" -> "Все"
        "zh" -> "全部"
        else -> "All"
    }
    val clearSearch: String get() = when (currentLocale) {
        "ru" -> "Сбросить поиск"
        "zh" -> "清除搜索"
        else -> "Clear search"
    }
    val statusWithSegments: String get() = when (currentLocale) {
        "ru" -> "С сегментами"
        "zh" -> "带分群"
        else -> "With segments"
    }
    val statusExperiments: String get() = when (currentLocale) {
        "ru" -> "Эксперименты"
        "zh" -> "实验"
        else -> "Experiments"
    }
    val statusEnabledLabel: String get() = when (currentLocale) {
        "ru" -> "Включены"
        "zh" -> "已启用"
        else -> "Enabled"
    }
    val statusDisabledLabel: String get() = when (currentLocale) {
        "ru" -> "Выключены"
        "zh" -> "已关闭"
        else -> "Disabled"
    }
    val noFlagsDescription: String get() = when (currentLocale) {
        "ru" -> "Создайте флаги для отслеживания крашей"
        "zh" -> "创建开关以跟踪崩溃率"
        else -> "Create flags to track crash rates"
    }

    // Navigation labels (sidebar/navbar)
    val dashboardNav: String get() = when (currentLocale) {
        "ru" -> "Дашборд"
        "zh" -> "仪表盘"
        else -> "Dashboard"
    }
    val flagsNav: String get() = when (currentLocale) {
        "ru" -> "Флаги"
        "zh" -> "开关"
        else -> "Flags"
    }
    val experimentsNav: String get() = when (currentLocale) {
        "ru" -> "Эксперименты"
        "zh" -> "实验"
        else -> "Experiments"
    }
    val analyticsNav: String get() = when (currentLocale) {
        "ru" -> "Аналитика"
        "zh" -> "分析"
        else -> "Analytics"
    }
    val crashNav: String get() = when (currentLocale) {
        "ru" -> "Краши"
        "zh" -> "崩溃"
        else -> "Crash"
    }
    val projectsNav: String get() = when (currentLocale) {
        "ru" -> "Проекты"
        "zh" -> "项目"
        else -> "Projects"
    }
    val changeRequestsNav: String get() = when (currentLocale) {
        "ru" -> "Заявки"
        "zh" -> "变更请求"
        else -> "Change requests"
    }
    val changeRequestsTitle: String get() = changeRequestsNav
    val changeRequestsSubtitle: String get() = when (currentLocale) {
        "ru" -> "Очередь изменений флага: создать, одобрить, отклонить, применить."
        "zh" -> "开关变更队列：创建、批准、拒绝、应用。"
        else -> "Queue of flag changes: create, approve, reject, apply."
    }
    val changeRequestsCreate: String get() = when (currentLocale) {
        "ru" -> "Создать заявку"
        "zh" -> "创建请求"
        else -> "Create request"
    }
    val changeRequestsFlagId: String get() = when (currentLocale) {
        "ru" -> "ID флага"
        "zh" -> "开关 ID"
        else -> "Flag ID"
    }
    val changeRequestsEnable: String get() = when (currentLocale) {
        "ru" -> "Включить"
        "zh" -> "启用"
        else -> "Enable"
    }
    val changeRequestsDisable: String get() = when (currentLocale) {
        "ru" -> "Выключить"
        "zh" -> "禁用"
        else -> "Disable"
    }
    val changeRequestsApprove: String get() = when (currentLocale) {
        "ru" -> "Одобрить"
        "zh" -> "批准"
        else -> "Approve"
    }
    val changeRequestsReject: String get() = when (currentLocale) {
        "ru" -> "Отклонить"
        "zh" -> "拒绝"
        else -> "Reject"
    }
    val changeRequestsApply: String get() = when (currentLocale) {
        "ru" -> "Применить"
        "zh" -> "应用"
        else -> "Apply"
    }
    val changeRequestsExpired: String get() = when (currentLocale) {
        "ru" -> "Истекла"
        "zh" -> "已过期"
        else -> "Expired"
    }
    val changeRequestsEmpty: String get() = when (currentLocale) {
        "ru" -> "Заявок пока нет"
        "zh" -> "暂无变更请求"
        else -> "No change requests yet"
    }
    val environmentsNav: String get() = when (currentLocale) {
        "ru" -> "Окружения"
        "zh" -> "环境"
        else -> "Environments"
    }
    val environmentsTitle: String get() = environmentsNav
    val environmentsSubtitle: String get() = when (currentLocale) {
        "ru" -> "Список окружений и переключатель для фильтра флагов."
        "zh" -> "环境列表，以及用于过滤开关的切换器。"
        else -> "List environments and switch which ones the flag list uses."
    }
    val environmentsCreate: String get() = when (currentLocale) {
        "ru" -> "Новое окружение"
        "zh" -> "新建环境"
        else -> "New environment"
    }
    val environmentsName: String get() = when (currentLocale) {
        "ru" -> "Имя"
        "zh" -> "名称"
        else -> "Name"
    }
    val environmentsKey: String get() = when (currentLocale) {
        "ru" -> "Ключ"
        "zh" -> "键"
        else -> "Key"
    }
    val environmentsUnavailable: String get() = when (currentLocale) {
        "ru" -> "Окружения недоступны"
        "zh" -> "环境不可用"
        else -> "Environments unavailable"
    }
    val environmentsSelected: String get() = when (currentLocale) {
        "ru" -> "выбрано"
        "zh" -> "已选"
        else -> "selected"
    }
    val environmentsAll: String get() = when (currentLocale) {
        "ru" -> "Все окружения"
        "zh" -> "全部环境"
        else -> "All environments"
    }
    val alertsNav: String get() = when (currentLocale) {
        "ru" -> "Оповещения"
        "zh" -> "告警"
        else -> "Alerts"
    }
    val tenantsNav: String get() = when (currentLocale) {
        "ru" -> "Тенанты"
        "zh" -> "租户"
        else -> "Tenants"
    }
    val settingsNav: String get() = when (currentLocale) {
        "ru" -> "Настройки"
        "zh" -> "设置"
        else -> "Settings"
    }
    val loginButton: String get() = when (currentLocale) {
        "ru" -> "Войти"
        "zh" -> "登录"
        else -> "Login"
    }
    val logoutButton: String get() = when (currentLocale) {
        "ru" -> "Выйти"
        "zh" -> "退出"
        else -> "Logout"
    }
    val userFallback: String get() = when (currentLocale) {
        "ru" -> "Пользователь"
        "zh" -> "用户"
        else -> "User"
    }
    val blog: String get() = when (currentLocale) {
        "ru" -> "Блог"
        "zh" -> "博客"
        else -> "Blog"
    }
    val github: String get() = when (currentLocale) {
        "ru" -> "GitHub"
        "zh" -> "GitHub"
        else -> "GitHub"
    }

    // Dashboard stats
    val totalFlagsStat: String get() = when (currentLocale) {
        "ru" -> "Всего флагов"
        "zh" -> "开关总数"
        else -> "Total Flags"
    }
    val withSegmentsStat: String get() = when (currentLocale) {
        "ru" -> "С сегментами"
        "zh" -> "带分群"
        else -> "With Segments"
    }
    val unresolvedAlerts: String get() = when (currentLocale) {
        "ru" -> "Неразрешённые оповещения"
        "zh" -> "未处理告警"
        else -> "Unresolved Alerts"
    }
    val viewAll: String get() = when (currentLocale) {
        "ru" -> "Смотреть все"
        "zh" -> "查看全部"
        else -> "View All"
    }
    val viewAllFlags: String get() = when (currentLocale) {
        "ru" -> "Все флаги"
        "zh" -> "全部开关"
        else -> "All flags"
    }
    val createFirstTenant: String get() = when (currentLocale) {
        "ru" -> "Создать первого тенанта →"
        "zh" -> "创建第一个租户 →"
        else -> "Create first tenant →"
    }
    val logInAdmin: String get() = when (currentLocale) {
        "ru" -> "Войти (админ) →"
        "zh" -> "管理员登录 →"
        else -> "Log in (admin) →"
    }

    // Auth / Login
    val signIn: String get() = when (currentLocale) {
        "ru" -> "Войти"
        "zh" -> "登录"
        else -> "Sign In"
    }
    val signingIn: String get() = when (currentLocale) {
        "ru" -> "Вход..."
        "zh" -> "正在登录..."
        else -> "Signing in..."
    }
    val welcomeToFlagent: String get() = when (currentLocale) {
        "ru" -> "Добро пожаловать в Flagent"
        "zh" -> "欢迎使用 Flagent"
        else -> "Welcome to Flagent"
    }
    val signInToManage: String get() = when (currentLocale) {
        "ru" -> "Войдите для управления feature flags"
        "zh" -> "登录以管理功能开关"
        else -> "Sign in to manage your feature flags"
    }
    val emailLabel: String get() = when (currentLocale) {
        "ru" -> "Email"
        "zh" -> "邮箱"
        else -> "Email"
    }
    val passwordLabel: String get() = when (currentLocale) {
        "ru" -> "Пароль"
        "zh" -> "密码"
        else -> "Password"
    }
    val rememberMeLabel: String get() = when (currentLocale) {
        "ru" -> "Запомнить меня"
        "zh" -> "记住我"
        else -> "Remember me"
    }
    val orSignInWithSso: String get() = when (currentLocale) {
        "ru" -> "Или войдите через SSO"
        "zh" -> "或使用 SSO 登录"
        else -> "Or sign in with SSO"
    }
    val loginWithSso: String get() = when (currentLocale) {
        "ru" -> "Войти через SSO"
        "zh" -> "使用 SSO 登录"
        else -> "Login with SSO"
    }
    val ssoSetupTitle: String get() = when (currentLocale) {
        "ru" -> "SSO ещё не настроен"
        "zh" -> "尚未配置 SSO"
        else -> "SSO is not configured yet"
    }
    val ssoSetupBody: String get() = when (currentLocale) {
        "ru" -> "SSO — вход через корпоративный IdP (Okta, Auth0, Azure AD, Keycloak) по OAuth/OIDC. Сначала войдите email и паролем администратора, откройте Settings → SSO Providers и добавьте провайдера: client id, secret, issuer или authorization URL. SAML в публичной сборке выключен. Пока провайдера нет, используйте обычный логин."
        "zh" -> "SSO 通过企业 IdP（Okta、Auth0、Azure AD、Keycloak）以 OAuth/OIDC 登录。请先用管理员邮箱和密码登录，打开 Settings → SSO Providers，填写 client id、secret、issuer 或 authorization URL。公开构建未启用 SAML。在配置提供方之前请使用邮箱密码登录。"
        else -> "SSO signs in through your IdP (Okta, Auth0, Azure AD, Keycloak) with OAuth/OIDC. Sign in with the admin email and password, open Settings → SSO Providers, and add a provider: client id, secret, issuer or authorization URL. SAML is off in the public build. Until a provider exists, use email and password."
    }
    val ssoChooseProvider: String get() = when (currentLocale) {
        "ru" -> "Выберите SSO-провайдера"
        "zh" -> "选择 SSO 提供方"
        else -> "Choose an SSO provider"
    }
    val ssoContinueWith: String get() = when (currentLocale) {
        "ru" -> "Продолжить"
        "zh" -> "继续"
        else -> "Continue"
    }
    val profileNav: String get() = when (currentLocale) {
        "ru" -> "Профиль"
        "zh" -> "个人资料"
        else -> "Profile"
    }
    val profileTitle: String get() = when (currentLocale) {
        "ru" -> "Профиль"
        "zh" -> "个人资料"
        else -> "Profile"
    }
    val profileEmail: String get() = when (currentLocale) {
        "ru" -> "Email"
        "zh" -> "邮箱"
        else -> "Email"
    }
    val profileName: String get() = when (currentLocale) {
        "ru" -> "Имя"
        "zh" -> "姓名"
        else -> "Name"
    }
    val profileAuthMethod: String get() = when (currentLocale) {
        "ru" -> "Вход"
        "zh" -> "登录方式"
        else -> "Sign-in"
    }
    val profileAdminPassword: String get() = when (currentLocale) {
        "ru" -> "Email и пароль администратора"
        "zh" -> "管理员邮箱和密码"
        else -> "Admin email and password"
    }
    val sidebarCore: String get() = when (currentLocale) {
        "ru" -> "Основное"
        "zh" -> "核心"
        else -> "Core"
    }
    val sidebarObserve: String get() = when (currentLocale) {
        "ru" -> "Наблюдение"
        "zh" -> "观测"
        else -> "Observe"
    }
    val sidebarCollapse: String get() = when (currentLocale) {
        "ru" -> "Свернуть меню"
        "zh" -> "收起菜单"
        else -> "Collapse menu"
    }
    val sidebarExpand: String get() = when (currentLocale) {
        "ru" -> "Развернуть меню"
        "zh" -> "展开菜单"
        else -> "Expand menu"
    }
    val dashboardCustomize: String get() = when (currentLocale) {
        "ru" -> "Настроить дашборд"
        "zh" -> "自定义仪表盘"
        else -> "Customize dashboard"
    }
    val dashboardCustomizeDone: String get() = when (currentLocale) {
        "ru" -> "Готово"
        "zh" -> "完成"
        else -> "Done"
    }
    val dashboardResetLayout: String get() = when (currentLocale) {
        "ru" -> "Сбросить"
        "zh" -> "重置"
        else -> "Reset"
    }
    val dashboardMoveUp: String get() = when (currentLocale) {
        "ru" -> "Выше"
        "zh" -> "上移"
        else -> "Move up"
    }
    val dashboardMoveDown: String get() = when (currentLocale) {
        "ru" -> "Ниже"
        "zh" -> "下移"
        else -> "Move down"
    }
    val dashboardHideWidget: String get() = when (currentLocale) {
        "ru" -> "Скрыть"
        "zh" -> "隐藏"
        else -> "Hide"
    }
    val dashboardShowWidget: String get() = when (currentLocale) {
        "ru" -> "Показать"
        "zh" -> "显示"
        else -> "Show"
    }
    val crashEmptyDashboard: String get() = when (currentLocale) {
        "ru" -> "Крашей пока нет. SDK присылает отчёты в POST /api/v1/crashes."
        "zh" -> "暂无崩溃。SDK 通过 POST /api/v1/crashes 上报。"
        else -> "No crashes yet. SDKs report to POST /api/v1/crashes."
    }
    fun dashboardWidgetTitle(id: String): String = when (id) {
        "stats" -> when (currentLocale) {
            "ru" -> "Сводка"
            "zh" -> "概览"
            else -> "Summary"
        }
        "metrics" -> analyticsNav
        "crash" -> crashNav
        "quickLinks" -> when (currentLocale) {
            "ru" -> "Быстрые ссылки"
            "zh" -> "快捷入口"
            else -> "Quick links"
        }
        "health" -> when (currentLocale) {
            "ru" -> "Здоровье"
            "zh" -> "健康状态"
            else -> "Health"
        }
        "topFlags" -> when (currentLocale) {
            "ru" -> "Топ флагов"
            "zh" -> "热门开关"
            else -> "Top flags"
        }
        "alerts" -> alertsNav
        "recent" -> when (currentLocale) {
            "ru" -> "Недавние флаги"
            "zh" -> "最近更新"
            else -> "Recently updated"
        }
        "actions" -> when (currentLocale) {
            "ru" -> "Быстрые действия"
            "zh" -> "快捷操作"
            else -> "Quick actions"
        }
        else -> id
    }
    val supportLink: String get() = when (currentLocale) {
        "ru" -> "Поддержка"
        "zh" -> "支持"
        else -> "Support"
    }
    val questionsAndGuides: String get() = when (currentLocale) {
        "ru" -> "Вопросы и гайды"
        "zh" -> "问题与指南"
        else -> "Questions & Guides"
    }
    val documentation: String get() = when (currentLocale) {
        "ru" -> "Документация"
        "zh" -> "文档"
        else -> "Documentation"
    }

    // Tenants
    val createTenant: String get() = when (currentLocale) {
        "ru" -> "Создать тенанта"
        "zh" -> "创建租户"
        else -> "Create Tenant"
    }
    val keyUniqueIdentifier: String get() = when (currentLocale) {
        "ru" -> "Ключ (уникальный идентификатор)"
        "zh" -> "Key（唯一标识）"
        else -> "Key (unique identifier)"
    }
    val nameLabel: String get() = when (currentLocale) {
        "ru" -> "Название"
        "zh" -> "名称"
        else -> "Name"
    }
    val ownerEmail: String get() = when (currentLocale) {
        "ru" -> "Email владельца"
        "zh" -> "所有者邮箱"
        else -> "Owner Email"
    }
    val tenantsOwnerHint: String get() = when (currentLocale) {
        "ru" -> "Владелец, которого вы указываете при создании тенанта, становится первым tenant‑пользователем с правами OWNER и появится во вкладке «Роли» на странице настроек."
        "zh" -> "创建租户时填写的所有者邮箱会成为第一个 OWNER 角色的租户用户，并出现在设置页的角色标签中。"
        else -> "The owner email you specify when creating a tenant becomes the first tenant user with OWNER role and will appear in the Roles tab on the Settings page."
    }
    val switchTenant: String get() = when (currentLocale) {
        "ru" -> "Переключить"
        "zh" -> "切换"
        else -> "Switch"
    }
    val allPlans: String get() = when (currentLocale) {
        "ru" -> "Все планы"
        "zh" -> "全部套餐"
        else -> "All plans"
    }
    val allStatuses: String get() = when (currentLocale) {
        "ru" -> "Все статусы"
        "zh" -> "全部状态"
        else -> "All statuses"
    }
    val noGrouping: String get() = when (currentLocale) {
        "ru" -> "Без группировки"
        "zh" -> "不分组"
        else -> "No grouping"
    }
    val groupByPlan: String get() = when (currentLocale) {
        "ru" -> "По плану"
        "zh" -> "按套餐分组"
        else -> "Group by plan"
    }
    val groupByStatus: String get() = when (currentLocale) {
        "ru" -> "По статусу"
        "zh" -> "按状态分组"
        else -> "Group by status"
    }
    val groupByFlag: String get() = when (currentLocale) {
        "ru" -> "По флагу"
        "zh" -> "按开关"
        else -> "By flag"
    }
    val filterByFlagPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Флаг"
        "zh" -> "开关"
        else -> "Flag"
    }
    val actionsLabel: String get() = when (currentLocale) {
        "ru" -> "Действия"
        "zh" -> "操作"
        else -> "Actions"
    }

    val createdAtLabel: String get() = when (currentLocale) {
        "ru" -> "Создан"
        "zh" -> "已创建"
        else -> "Created"
    }

    // Pagination (override if different from previous/next)
    val previousLabel: String get() = when (currentLocale) {
        "ru" -> "Назад"
        "zh" -> "上一页"
        else -> "Previous"
    }
    val nextLabel: String get() = when (currentLocale) {
        "ru" -> "Вперёд"
        "zh" -> "下一页"
        else -> "Next"
    }

    // Crash / Analytics / Alerts / Experiments
    val crashAnalytics: String get() = when (currentLocale) {
        "ru" -> "Аналитика крашей"
        "zh" -> "崩溃分析"
        else -> "Crash Analytics"
    }
    val crashAnalyticsDescription: String get() = when (currentLocale) {
        "ru" -> "Отчёты о крашах из SDK и частота крашей по флагам. Интеграция с обнаружением аномалий и Smart Rollout."
        "zh" -> "跟踪来自 SDK 的崩溃报告和各开关崩溃率。与异常检测和智能放量集成。"
        else -> "Track crash reports from SDK and crash rate per flag. Integrates with Anomaly Detection and Smart Rollout."
    }
    val crashEmptyTitle: String get() = when (currentLocale) {
        "ru" -> "Крашей пока нет"
        "zh" -> "暂无崩溃"
        else -> "No crashes yet"
    }
    val crashEmptyDescription: String get() = when (currentLocale) {
        "ru" -> "Подключите reporter в SDK: создайте FlagentCrashReporter и вызовите install() при старте приложения. Если на сервере включён JWT, передайте FLAGENT_INGEST_KEY."
        "zh" -> "在 SDK 中接入 reporter：创建 FlagentCrashReporter 并在应用启动时调用 install()。若服务器启用了 JWT，请传入 FLAGENT_INGEST_KEY。"
        else -> "Connect the reporter in the SDK: create FlagentCrashReporter and call install() at app startup. If JWT is on, pass FLAGENT_INGEST_KEY."
    }
    val crashReports: String get() = when (currentLocale) {
        "ru" -> "Отчёты о крашах"
        "zh" -> "崩溃报告"
        else -> "Crash reports"
    }
    val byFlagsCrashRate: String get() = when (currentLocale) {
        "ru" -> "По флагам (CRASH_RATE)"
        "zh" -> "按开关（CRASH_RATE）"
        else -> "By flags (CRASH_RATE)"
    }
    val ensureApiKeySet: String get() = when (currentLocale) {
        "ru" -> "Убедитесь, что задан X-API-Key (Настройки или после создания тенанта)."
        "zh" -> "请确认已设置 X-API-Key（在设置中，或创建租户之后）。"
        else -> "Ensure X-API-Key is set (Settings or after creating a tenant)."
    }
    val retry: String get() = when (currentLocale) {
        "ru" -> "Повторить"
        "zh" -> "重试"
        else -> "Retry"
    }
    val viewCrashRate: String get() = when (currentLocale) {
        "ru" -> "Смотреть CRASH_RATE →"
        "zh" -> "查看 CRASH_RATE →"
        else -> "View CRASH_RATE →"
    }
    val copyLabel: String get() = when (currentLocale) {
        "ru" -> "Копировать"
        "zh" -> "复制"
        else -> "Copy"
    }
    val anomalyAlerts: String get() = when (currentLocale) {
        "ru" -> "Оповещения об аномалиях"
        "zh" -> "异常告警"
        else -> "Anomaly Alerts"
    }
    val resolved: String get() = when (currentLocale) {
        "ru" -> "Разрешено"
        "zh" -> "已处理"
        else -> "Resolved"
    }
    val resolve: String get() = when (currentLocale) {
        "ru" -> "Разрешить"
        "zh" -> "处理"
        else -> "Resolve"
    }
    val abStatistics: String get() = when (currentLocale) {
        "ru" -> "A/B статистика"
        "zh" -> "A/B 统计"
        else -> "A/B Statistics"
    }
    val noConversionData: String get() = when (currentLocale) {
        "ru" -> "Нет данных конверсии. Отправьте метрики CONVERSION_RATE с variantId для отображения A/B статистики."
        "zh" -> "没有转化数据。请发送带 variantId 的 CONVERSION_RATE 指标以查看 A/B 统计。"
        else -> "No conversion data. Send CONVERSION_RATE metrics with variantId to see A/B stats."
    }
    val variantLabel: String get() = when (currentLocale) {
        "ru" -> "Вариант"
        "zh" -> "变体"
        else -> "Variant"
    }
    val sample: String get() = when (currentLocale) {
        "ru" -> "Выборка"
        "zh" -> "样本"
        else -> "Sample"
    }
    val conversions: String get() = when (currentLocale) {
        "ru" -> "Конверсии"
        "zh" -> "转化"
        else -> "Conversions"
    }
    val rate: String get() = when (currentLocale) {
        "ru" -> "Доля"
        "zh" -> "比率"
        else -> "Rate"
    }
    val dauByDay: String get() = when (currentLocale) {
        "ru" -> "DAU по дням"
        "zh" -> "按日 DAU"
        else -> "DAU by day"
    }
    val dailyActiveUsers: String get() = when (currentLocale) {
        "ru" -> "Активные пользователи по дням"
        "zh" -> "日活跃用户"
        else -> "Daily active users"
    }
    val topEvents: String get() = when (currentLocale) {
        "ru" -> "Топ событий"
        "zh" -> "热门事件"
        else -> "Top events"
    }
    val noAnalyticsEventsYet: String get() = when (currentLocale) {
        "ru" -> "Событий аналитики пока нет. Используйте logEvent() в SDK для отправки событий."
        "zh" -> "还没有分析事件。请用 SDK 的 logEvent() 发送事件。"
        else -> "No analytics events yet. Use SDK logEvent() to send events."
    }
    val allMetrics: String get() = when (currentLocale) {
        "ru" -> "Все метрики"
        "zh" -> "全部指标"
        else -> "All Metrics"
    }
    val lastHour: String get() = when (currentLocale) {
        "ru" -> "Последний час"
        "zh" -> "最近 1 小时"
        else -> "Last Hour"
    }
    val last24Hours: String get() = when (currentLocale) {
        "ru" -> "Последние 24 часа"
        "zh" -> "最近 24 小时"
        else -> "Last 24 Hours"
    }
    val anomalyDetectionNotEnabled: String get() = when (currentLocale) {
        "ru" -> "Функция обнаружения аномалий не включена"
        "zh" -> "未启用异常检测"
        else -> "Anomaly Detection feature is not enabled"
    }
    val monitorAndResolveAlerts: String get() = when (currentLocale) {
        "ru" -> "Мониторинг и разрешение оповещений по всем флагам"
        "zh" -> "监控并处理所有开关的异常告警"
        else -> "Monitor and resolve anomaly alerts across all flags"
    }
    val noUnresolvedAlerts: String get() = when (currentLocale) {
        "ru" -> "Нет неразрешённых оповещений"
        "zh" -> "没有未处理告警"
        else -> "No unresolved alerts"
    }
    val allAnomaliesResolved: String get() = when (currentLocale) {
        "ru" -> "Все аномалии разрешены"
        "zh" -> "所有异常均已处理"
        else -> "All anomalies have been resolved"
    }
    fun metricDetected(metricType: String, detectedAt: String): String = when (currentLocale) {
        "ru" -> "Метрика: $metricType • Обнаружено: $detectedAt"
        "zh" -> "指标：$metricType • 发现时间：$detectedAt"
        else -> "Metric: $metricType • Detected: $detectedAt"
    }
    val importFlags: String get() = when (currentLocale) {
        "ru" -> "Импорт флагов"
        "zh" -> "导入开关"
        else -> "Import Flags"
    }
    val importFlagsPasteHint: String get() = when (currentLocale) {
        "ru" -> "Вставьте YAML или JSON в формате GitOps (из Экспорта) или экспорт Unleash. Существующие флаги с совпадающими ключами будут обновлены."
        "zh" -> "粘贴 GitOps 格式的 YAML 或 JSON（来自导出），或 Unleash 功能导出。key 相同的已有开关会被更新。"
        else -> "Paste YAML or JSON in GitOps format (from Export), or an Unleash feature export. Existing flags with matching keys will be updated."
    }
    val formatLabel: String get() = when (currentLocale) {
        "ru" -> "Формат:"
        "zh" -> "格式："
        else -> "Format:"
    }
    val importComplete: String get() = when (currentLocale) {
        "ru" -> "Импорт завершён"
        "zh" -> "导入完成"
        else -> "Import complete"
    }
    fun importCreatedUpdated(created: Int, updated: Int): String = when (currentLocale) {
        "ru" -> "Создано: $created, Обновлено: $updated"
        "zh" -> "已创建：$created，已更新：$updated"
        else -> "Created: $created, Updated: $updated"
    }
    val errorsLabel: String get() = when (currentLocale) {
        "ru" -> "Ошибки:"
        "zh" -> "错误："
        else -> "Errors:"
    }
    val webhooks: String get() = when (currentLocale) {
        "ru" -> "Webhooks"
        "zh" -> "Webhooks"
        else -> "Webhooks"
    }
    val webhooksDescription: String get() = when (currentLocale) {
        "ru" -> "Уведомление внешних систем при изменении флагов. Настройте URL для получения событий (flag.created, flag.updated и т.д.) с опциональной HMAC подписью."
        "zh" -> "开关变更时通知外部系统。配置 URL 以接收事件（flag.created、flag.updated 等），可选 HMAC 签名。"
        else -> "Notify external systems when flags change. Configure URLs to receive events (flag.created, flag.updated, etc.) with optional HMAC signature."
    }
    val noWebhooksConfigured: String get() = when (currentLocale) {
        "ru" -> "Webhooks не настроены. Добавьте URL для получения уведомлений об изменениях флагов."
        "zh" -> "尚未配置 webhook。添加一个以接收开关变更通知。"
        else -> "No webhooks configured. Add one to receive flag change notifications."
    }
    val urlLabel: String get() = when (currentLocale) {
        "ru" -> "URL"
        "zh" -> "URL"
        else -> "URL"
    }
    val eventsLabel: String get() = when (currentLocale) {
        "ru" -> "События"
        "zh" -> "事件"
        else -> "Events"
    }
    val secretOptionalHmac: String get() = when (currentLocale) {
        "ru" -> "Секрет (опционально, для HMAC)"
        "zh" -> "Secret（可选，用于 HMAC）"
        else -> "Secret (optional, for HMAC)"
    }
    val rolesAndPermissions: String get() = when (currentLocale) {
        "ru" -> "Роли и права"
        "zh" -> "角色与权限"
        else -> "Roles & Permissions"
    }
    val manageRolesDescription: String get() = when (currentLocale) {
        "ru" -> "Управление ролями и назначение прав tenant‑пользователям."
        "zh" -> "管理角色并为租户用户分配权限。"
        else -> "Manage roles and assign permissions to tenant users."
    }
    val availableRoles: String get() = when (currentLocale) {
        "ru" -> "Доступные роли"
        "zh" -> "可用角色"
        else -> "Available Roles"
    }
    val rolesTenantUsersHint: String get() = when (currentLocale) {
        "ru" -> "На этой вкладке назначаются роли пользователей инстанса. Пользователи появляются из админки или после входа по OAuth/OIDC."
        "zh" -> "此页面为实例用户分配角色。用户来自管理员管理或 OAuth/OIDC 登录。"
        else -> "This screen assigns roles for instance users. Users come from admin management or OAuth/OIDC login."
    }
    val builtIn: String get() = when (currentLocale) {
        "ru" -> "Встроенная"
        "zh" -> "内置"
        else -> "Built-in"
    }
    val usersLabel: String get() = when (currentLocale) {
        "ru" -> "Пользователи"
        "zh" -> "用户"
        else -> "Users"
    }
    fun roleLabel(role: String): String = when (currentLocale) {
        "ru" -> "Роль: $role"
        "zh" -> "角色：$role"
        else -> "Role: $role"
    }
    val adminUsersTab: String get() = when (currentLocale) {
        "ru" -> "Пользователи"
        "zh" -> "用户"
        else -> "Users"
    }
    val adminUsersDescription: String get() = when (currentLocale) {
        "ru" -> "Управление учётными записями администраторов (вход в UI)."
        "zh" -> "管理管理员账号（界面登录）。"
        else -> "Manage admin user accounts (UI login)."
    }
    val adminUsersExtraHint: String get() = when (currentLocale) {
        "ru" -> "Эти аккаунты входят в веб‑интерфейс Flagent и всегда имеют полный доступ к админке. Для разграничения доступа команд к данным конкретного тенанта используйте вкладку «Роли» (tenant‑пользователи и RBAC)."
        "zh" -> "这些账号登录 Flagent 管理界面，并始终拥有完整权限。要控制哪些团队能访问某个租户的数据，请使用角色标签（租户用户和 RBAC）。"
        else -> "These accounts sign in to the Flagent admin UI and always have full access. To control which teams can access data of a specific tenant, use the Roles tab (tenant users and RBAC)."
    }
    val addUser: String get() = when (currentLocale) {
        "ru" -> "Добавить пользователя"
        "zh" -> "添加用户"
        else -> "Add user"
    }
    val editUser: String get() = when (currentLocale) {
        "ru" -> "Редактировать"
        "zh" -> "编辑"
        else -> "Edit"
    }
    val blockUser: String get() = when (currentLocale) {
        "ru" -> "Заблокировать"
        "zh" -> "封禁"
        else -> "Block"
    }
    val unblockUser: String get() = when (currentLocale) {
        "ru" -> "Разблокировать"
        "zh" -> "解封"
        else -> "Unblock"
    }
    val deleteUser: String get() = when (currentLocale) {
        "ru" -> "Удалить"
        "zh" -> "删除"
        else -> "Delete"
    }
    val confirmBlockUserTitle: String get() = when (currentLocale) {
        "ru" -> "Заблокировать пользователя?"
        "zh" -> "封禁该用户？"
        else -> "Block user?"
    }
    val confirmBlockUserMessage: String get() = when (currentLocale) {
        "ru" -> "Пользователь не сможет войти в систему до разблокировки."
        "zh" -> "解封前该用户无法登录。"
        else -> "The user will not be able to log in until unblocked."
    }
    val confirmUnblockUserTitle: String get() = when (currentLocale) {
        "ru" -> "Разблокировать пользователя?"
        "zh" -> "解封该用户？"
        else -> "Unblock user?"
    }
    val confirmDeleteUserTitle: String get() = when (currentLocale) {
        "ru" -> "Удалить пользователя?"
        "zh" -> "删除用户？"
        else -> "Delete user?"
    }
    val confirmDeleteUserMessage: String get() = when (currentLocale) {
        "ru" -> "Учётная запись будет удалена. Восстановление невозможно."
        "zh" -> "账号将被删除，且无法撤销。"
        else -> "The account will be removed. This cannot be undone."
    }
    val userStatusActive: String get() = when (currentLocale) {
        "ru" -> "Активен"
        "zh" -> "启用"
        else -> "Active"
    }
    val userStatusBlocked: String get() = when (currentLocale) {
        "ru" -> "Заблокирован"
        "zh" -> "已封禁"
        else -> "Blocked"
    }
    val emailPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Email"
        "zh" -> "邮箱"
        else -> "Email"
    }
    val passwordPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Пароль"
        "zh" -> "密码"
        else -> "Password"
    }
    val namePlaceholder: String get() = when (currentLocale) {
        "ru" -> "Имя (опционально)"
        "zh" -> "名称（可选）"
        else -> "Name (optional)"
    }
    val newPasswordPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Новый пароль (оставьте пустым, чтобы не менять)"
        "zh" -> "新密码（留空则保持不变）"
        else -> "New password (leave blank to keep)"
    }
    val exportData: String get() = when (currentLocale) {
        "ru" -> "Экспорт данных"
        "zh" -> "导出数据"
        else -> "Export Data"
    }
    val excludeSnapshots: String get() = when (currentLocale) {
        "ru" -> "Исключить снапшоты (уменьшить размер файла)"
        "zh" -> "排除快照（减小文件）"
        else -> "Exclude snapshots (reduce file size)"
    }
    val subscription: String get() = when (currentLocale) {
        "ru" -> "Подписка"
        "zh" -> "订阅"
        else -> "Subscription"
    }
    val smartRolloutAi: String get() = when (currentLocale) {
        "ru" -> "Smart Rollout (на базе ИИ)"
        "zh" -> "智能放量（AI）"
        else -> "Smart Rollout (AI-Powered)"
    }
    fun segmentIdLabel(id: Int): String = when (currentLocale) {
        "ru" -> "Сегмент #$id"
        "zh" -> "分群 #$id"
        else -> "Segment #$id"
    }
    fun targetCurrentRollout(target: Int, current: Int): String = when (currentLocale) {
        "ru" -> "Цель: ${target}% | Текущий: ${current}%"
        "zh" -> "目标：${target}% | 当前：${current}%"
        else -> "Target: ${target}% | Current: ${current}%"
    }
    val executeRolloutStep: String get() = when (currentLocale) {
        "ru" -> "Выполнить шаг rollout"
        "zh" -> "执行放量步骤"
        else -> "Execute Rollout Step"
    }
    val comingSoon: String get() = when (currentLocale) {
        "ru" -> "Скоро. Следите за новостями Flagent, гайдами и лучшими практиками."
        "zh" -> "即将推出。关注 Flagent 动态、教程和最佳实践。"
        else -> "Coming soon. Stay updated with Flagent news, tutorials, and best practices."
    }
    val goToGitHubDiscussions: String get() = when (currentLocale) {
        "ru" -> "Перейти в GitHub Discussions"
        "zh" -> "前往 GitHub Discussions"
        else -> "Go to GitHub Discussions"
    }
    val backToHome: String get() = when (currentLocale) {
        "ru" -> "На главную"
        "zh" -> "返回首页"
        else -> "Back to Home"
    }
    val ssoProviders: String get() = when (currentLocale) {
        "ru" -> "SSO провайдеры"
        "zh" -> "SSO 提供方"
        else -> "SSO Providers"
    }
    val signInShort: String get() = when (currentLocale) {
        "ru" -> "Войти"
        "zh" -> "登录"
        else -> "Sign in"
    }
    val getStarted: String get() = when (currentLocale) {
        "ru" -> "Начать"
        "zh" -> "开始使用"
        else -> "Get Started"
    }
    val subscribe: String get() = when (currentLocale) {
        "ru" -> "Подписаться"
        "zh" -> "订阅"
        else -> "Subscribe"
    }
    val newsletter: String get() = when (currentLocale) {
        "ru" -> "Рассылка"
        "zh" -> "订阅通讯"
        else -> "Newsletter"
    }
    val poweredByOpenSource: String get() = when (currentLocale) {
        "ru" -> "На базе открытого кода"
        "zh" -> "由开源驱动"
        else -> "Powered by open source"
    }
    val noTenantYet: String get() = when (currentLocale) {
        "ru" -> "Тенанта ещё нет? "
        "zh" -> "还没有租户？"
        else -> "No tenant yet? "
    }
    val createYourFirstTenant: String get() = when (currentLocale) {
        "ru" -> "Создать первого тенанта"
        "zh" -> "创建第一个租户"
        else -> "Create your first tenant"
    }
    val toGetStarted: String get() = when (currentLocale) {
        "ru" -> " чтобы начать."
        "zh" -> "，即可开始。"
        else -> " to get started."
    }
    val metricsTab: String get() = when (currentLocale) {
        "ru" -> "Метрики"
        "zh" -> "指标"
        else -> "Metrics"
    }
    val noTenants: String get() = when (currentLocale) {
        "ru" -> "Нет тенантов"
        "zh" -> "没有租户"
        else -> "No tenants"
    }
    val createFirstTenantDescription: String get() = when (currentLocale) {
        "ru" -> "Создайте первого тенанта для начала работы"
        "zh" -> "创建第一个租户以开始使用"
        else -> "Create your first tenant to get started"
    }
    val selectTenantToContinue: String get() = when (currentLocale) {
        "ru" -> "Выберите тенанта ниже, чтобы продолжить, или создайте нового."
        "zh" -> "选择下方租户以继续，或新建一个。"
        else -> "Select a tenant below to continue, or create a new one."
    }
    val tenantApiKeyOnlyInThisBrowser: String get() = when (currentLocale) {
        "ru" -> "API‑ключ сохраняется только для тенантов, созданных в этом браузере."
        "zh" -> "只有在此浏览器创建的租户保存了 API key。"
        else -> "Only tenants created in this browser have an API key saved."
    }
    val apiKeyNotAvailableForTenant: String get() = when (currentLocale) {
        "ru" -> "API‑ключ этого тенанта не сохранён в этом браузере. Создайте нового тенанта или выберите тенанта, созданного здесь."
        "zh" -> "此浏览器未保存该租户的 API key。请新建租户，或使用在此创建的租户。"
        else -> "API key for this tenant is not stored in this browser. Create a new tenant or use one you created here."
    }
    val useApiKeyFromAnotherDevice: String get() = when (currentLocale) {
        "ru" -> "Войти по API‑ключу с другого устройства"
        "zh" -> "使用其他设备上的 API key"
        else -> "Use API key from another device"
    }
    val useApiKeyFromAnotherDeviceDescription: String get() = when (currentLocale) {
        "ru" -> "Если вы создали тенанта в другом браузере или сохранили ключ — вставьте его ниже."
        "zh" -> "如果租户是在其他浏览器创建的，或你保存了 API key，请粘贴到下方。"
        else -> "If you created a tenant in another browser or have the API key saved — paste it below."
    }
    val useThisKey: String get() = when (currentLocale) {
        "ru" -> "Использовать этот ключ"
        "zh" -> "使用此密钥"
        else -> "Use this key"
    }
    val apiKeyPastePlaceholder: String get() = when (currentLocale) {
        "ru" -> "Вставьте API‑ключ тенанта"
        "zh" -> "粘贴租户 API key"
        else -> "Paste tenant API key"
    }
    val invalidApiKeyOrNotEnterprise: String get() = when (currentLocale) {
        "ru" -> "Неверный ключ или функция недоступна (нужен Flagent Enterprise)."
        "zh" -> "API key 无效，或该功能不可用（需要 Flagent Enterprise）。"
        else -> "Invalid API key or feature not available (Flagent Enterprise required)."
    }
    val tenantCreatedSaveKey: String get() = when (currentLocale) {
        "ru" -> "Тенант создан. Сохраните API‑ключ сейчас — позже он не будет показан снова."
        "zh" -> "租户已创建。请立即保存 API key，之后不会再显示。"
        else -> "Tenant created. Save your API key now — it won't be shown again."
    }
    val apiKeyUseHint: String get() = when (currentLocale) {
        "ru" -> "Используйте ключ в приложении (заголовок X-API-Key) или вставьте его на странице «Тенанты» в другом браузере."
        "zh" -> "在应用中使用此密钥（X-API-Key 头），或在其他浏览器的租户页粘贴。"
        else -> "Use this key in your app (X-API-Key header) or paste it on the Tenants page in another browser."
    }
    val copyApiKey: String get() = when (currentLocale) {
        "ru" -> "Копировать ключ"
        "zh" -> "复制密钥"
        else -> "Copy key"
    }
    val copiedToClipboard: String get() = when (currentLocale) {
        "ru" -> "Скопировано"
        "zh" -> "已复制！"
        else -> "Copied!"
    }
    val continueToDashboard: String get() = when (currentLocale) {
        "ru" -> "Перейти в дашборд"
        "zh" -> "进入仪表盘"
        else -> "Continue to Dashboard"
    }
    val afterCreateYouWillGetApiKey: String get() = when (currentLocale) {
        "ru" -> "После создания вы получите API‑ключ. Сохраните его — он понадобится для SDK и входа с другого устройства."
        "zh" -> "创建后会得到 API key。请保存，SDK 配置和在其他设备登录时需要它。"
        else -> "After creation you'll get an API key. Save it — you'll need it for SDK config and to sign in from another device."
    }
    val createApiKey: String get() = when (currentLocale) {
        "ru" -> "Выдать ключ"
        "zh" -> "创建 API key"
        else -> "Create API key"
    }
    val createApiKeyForTenant: String get() = when (currentLocale) {
        "ru" -> "Новый API‑ключ для тенанта"
        "zh" -> "租户的新 API key"
        else -> "New API key for tenant"
    }
    val createApiKeyNamePlaceholder: String get() = when (currentLocale) {
        "ru" -> "Например: Recovery, Production"
        "zh" -> "例如 Recovery、Production"
        else -> "e.g. Recovery, Production"
    }
    val newKeyCreatedSaveNow: String get() = when (currentLocale) {
        "ru" -> "Новый ключ создан. Сохраните его — он больше не будет показан."
        "zh" -> "新密钥已创建。请立即保存，之后不会再显示。"
        else -> "New key created. Save it now — it won't be shown again."
    }
    val useThisKeyInThisBrowser: String get() = when (currentLocale) {
        "ru" -> "Использовать в этом браузере"
        "zh" -> "在此浏览器使用"
        else -> "Use in this browser"
    }
    val closeButton: String get() = when (currentLocale) {
        "ru" -> "Закрыть"
        "zh" -> "关闭"
        else -> "Close"
    }
    val noTenantsMatchFilters: String get() = when (currentLocale) {
        "ru" -> "Нет тенантов по фильтрам"
        "zh" -> "没有租户符合筛选"
        else -> "No tenants match filters"
    }
    val tryAdjustingFilters: String get() = when (currentLocale) {
        "ru" -> "Измените поиск или фильтры"
        "zh" -> "请调整搜索或筛选"
        else -> "Try adjusting search or filters"
    }
    val clearFilters: String get() = when (currentLocale) {
        "ru" -> "Сбросить фильтры"
        "zh" -> "清除筛选"
        else -> "Clear filters"
    }
    val searchByNameOrKey: String get() = when (currentLocale) {
        "ru" -> "Поиск по названию или ключу"
        "zh" -> "按名称或 key 搜索"
        else -> "Search by name or key"
    }
    val keyColumn: String get() = when (currentLocale) {
        "ru" -> "Ключ"
        "zh" -> "Key"
        else -> "Key"
    }
    val contentRequired: String get() = when (currentLocale) {
        "ru" -> "Нужно содержимое"
        "zh" -> "需要填写内容"
        else -> "Content is required"
    }
    val importPlaceholder: String get() = when (currentLocale) {
        "ru" -> "Вставьте GitOps YAML или JSON, либо экспорт Unleash..."
        "zh" -> "粘贴 GitOps YAML 或 JSON，或 Unleash 导出..."
        else -> "Paste GitOps YAML or JSON, or an Unleash export..."
    }
    val importing: String get() = when (currentLocale) {
        "ru" -> "Импорт..."
        "zh" -> "正在导入..."
        else -> "Importing..."
    }
    val importAction: String get() = when (currentLocale) {
        "ru" -> "Импорт"
        "zh" -> "导入"
        else -> "Import"
    }
    val noUsersYet: String get() = when (currentLocale) {
        "ru" -> "Пользователей пока нет. Добавьте первого."
        "zh" -> "还没有用户。请添加一个。"
        else -> "No users yet. Add one to get started."
    }
    fun showingUsers(shown: Int, total: Long): String = when (currentLocale) {
        "ru" -> "Показано $shown из $total"
        "zh" -> "显示 $shown / $total"
        else -> "Showing $shown of $total"
    }
    val hmacSecretSet: String get() = when (currentLocale) {
        "ru" -> "HMAC secret задан"
        "zh" -> "已设置 HMAC secret"
        else -> "HMAC secret is set"
    }
    val secretKeepCurrent: String get() = when (currentLocale) {
        "ru" -> "Secret (оставьте пустым, чтобы не менять)"
        "zh" -> "Secret（留空则保持当前值）"
        else -> "Secret (leave blank to keep current)"
    }
    val addWebhook: String get() = when (currentLocale) {
        "ru" -> "+ Добавить webhook"
        "zh" -> "+ 添加 webhook"
        else -> "+ Add Webhook"
    }
    fun flagVariantCount(n: Int): String = when (currentLocale) {
        "ru" -> "$n ${ruCountWord(n, "вариант", "варианта", "вариантов")}"
        "zh" -> "$n 个变体"
        else -> if (n == 1) "1 variant" else "$n variants"
    }
    fun flagSegmentCount(n: Int): String = when (currentLocale) {
        "ru" -> "$n ${ruCountWord(n, "сегмент", "сегмента", "сегментов")}"
        "zh" -> "$n 个分群"
        else -> if (n == 1) "1 segment" else "$n segments"
    }
    private fun ruCountWord(n: Int, one: String, few: String, many: String): String {
        val mod10 = n % 10
        val mod100 = n % 100
        return when {
            mod10 == 1 && mod100 != 11 -> one
            mod10 in 2..4 && mod100 !in 12..14 -> few
            else -> many
        }
    }
    fun invalidJsonInEntityContext(reason: String?): String = when (currentLocale) {
        "ru" -> "Невалидный JSON в контексте сущности: ${reason ?: ""}".trimEnd()
        "zh" -> "实体上下文中的 JSON 无效：${reason ?: ""}".trimEnd()
        else -> "Invalid JSON in entity context: ${reason ?: ""}".trimEnd()
    }
    fun invalidJsonInEntities(reason: String?): String = when (currentLocale) {
        "ru" -> "Невалидный JSON в списке сущностей: ${reason ?: ""}".trimEnd()
        "zh" -> "实体列表中的 JSON 无效：${reason ?: ""}".trimEnd()
        else -> "Invalid JSON in entities: ${reason ?: ""}".trimEnd()
    }
    val failedToEvaluateFlag: String get() = when (currentLocale) {
        "ru" -> "Не удалось вычислить флаг"
        "zh" -> "无法评估开关"
        else -> "Failed to evaluate flag"
    }
    val failedToEvaluateBatch: String get() = when (currentLocale) {
        "ru" -> "Не удалось выполнить пакетную оценку"
        "zh" -> "无法批量评估"
        else -> "Failed to evaluate batch"
    }
    val enterpriseBadge: String get() = when (currentLocale) {
        "ru" -> "ENTERPRISE"
        "zh" -> "企业版"
        else -> "ENTERPRISE"
    }
    val openSourceBadge: String get() = when (currentLocale) {
        "ru" -> "OPEN SOURCE"
        "zh" -> "开源版"
        else -> "OPEN SOURCE"
    }
    val smartRolloutFeature: String get() = when (currentLocale) {
        "ru" -> "Smart Rollout"
        "zh" -> "智能放量"
        else -> "Smart Rollout"
    }
    val anomalyDetectionFeature: String get() = when (currentLocale) {
        "ru" -> "Обнаружение аномалий"
        "zh" -> "异常检测"
        else -> "Anomaly Detection"
    }
    val realtimeUpdatesFeature: String get() = when (currentLocale) {
        "ru" -> "Обновления в реальном времени"
        "zh" -> "实时更新"
        else -> "Real-time Updates"
    }
    val advancedAnalyticsFeature: String get() = when (currentLocale) {
        "ru" -> "Расширенная аналитика"
        "zh" -> "高级分析"
        else -> "Advanced Analytics"
    }
    val testNotificationSent: String get() = when (currentLocale) {
        "ru" -> "Тестовое уведомление отправлено."
        "zh" -> "测试通知已发送。"
        else -> "Test notification sent."
    }
    val failedToSendNotification: String get() = when (currentLocale) {
        "ru" -> "Не удалось отправить."
        "zh" -> "发送失败。"
        else -> "Failed to send."
    }
    val emailAndPasswordRequired: String get() = when (currentLocale) {
        "ru" -> "Нужны email и пароль"
        "zh" -> "需要填写邮箱和密码"
        else -> "Email and password are required"
    }
    val deleteWebhook: String get() = when (currentLocale) {
        "ru" -> "Удалить webhook"
        "zh" -> "删除 webhook"
        else -> "Delete webhook"
    }
    fun deleteWebhookTo(url: String): String = when (currentLocale) {
        "ru" -> "Удалить webhook на $url?"
        "zh" -> "删除指向 $url 的 webhook？"
        else -> "Delete webhook to $url?"
    }
    val addWebhookTitle: String get() = when (currentLocale) {
        "ru" -> "Добавить webhook"
        "zh" -> "添加 webhook"
        else -> "Add Webhook"
    }
    val editWebhook: String get() = when (currentLocale) {
        "ru" -> "Изменить webhook"
        "zh" -> "编辑 webhook"
        else -> "Edit Webhook"
    }
}
