package io.github.corvus400.fictionaldrugdiseaserefmockserver.fixture.drug

import io.github.corvus400.fictionaldrugdiseaserefmockserver.fixture.FixtureProvider
import io.github.corvus400.fictionaldrugdiseaserefmockserver.fixture.validation.DrugFixtureValidator
import io.github.corvus400.fictionaldrugdiseaserefmockserver.model.drug.Drug
import io.github.corvus400.fictionaldrugdiseaserefmockserver.model.drug.DrugListResponse
import io.github.corvus400.fictionaldrugdiseaserefmockserver.model.drug.DrugSummary
import io.github.corvus400.fictionaldrugdiseaserefmockserver.model.drug.toSummary
import io.github.corvus400.fictionaldrugdiseaserefmockserver.search.DrugSearchService
import io.github.corvus400.fictionaldrugdiseaserefmockserver.search.DrugSortKey
import io.github.corvus400.fictionaldrugdiseaserefmockserver.search.SearchDefaults
import kotlin.math.ceil

/**
 * `/drugs` 一覧エンドポイント向け FixtureProvider。
 *
 * - `default` シナリオは DI 経由で注入された 120 件の Drug を `DEFAULT_PAGE_SIZE` (=20) で
 *   ページングした envelope `DrugListResponse` を返す。
 * - `empty` シナリオは `items` が 0 件、`totalCount` / `totalPages` も 0 の envelope を返し、
 *   UI の空状態回帰を検証できる。
 *
 * 起動時に `DrugFixtureValidator` で fixture の整合性を fail-fast 検証する。validator が violation を
 * 検出した場合は起動をブロックし、CI で早期に気付ける。
 *
 * `scenarios` / `scenarioTitles` は `FixtureProvider<T>` 契約のためインターフェース経由でのみ読まれる。
 * IntelliJ は具象クラスの直接参照のみ辿るため誤検知が出るので `@Suppress` で固定する
 * (`.claude/rules/kotlin-inspection.md` の FixtureProvider 例外条項)。
 * `RedundantSuppression` 自体も IntelliJ 偽陽性のため同時に抑制する。
 */
@Suppress("unused", "RedundantSuppression")
class DrugListFixtures(
    drugs: List<Drug>,
) : FixtureProvider<DrugListResponse> {
    init {
        val violations = DrugFixtureValidator.validate(drugs = drugs)
        require(value = violations.isEmpty()) {
            "DrugListFixtures violations: $violations"
        }
    }

    private val summaries: List<DrugSummary> = drugs.map { drug -> drug.toSummary() }

    /**
     * `/drugs/{id}` 詳細用の id → Drug 参照テーブル。
     *
     * Phase 9-5a / 9-6a で `DrugListFixtures` 経由の詳細解決に切り替える際に利用する
     * (Issue #54)。
     */
    val allDrugsById: Map<String, Drug> = drugs.associateBy { drug -> drug.id }

    /**
     * シナリオ別の `DrugSummary` 全件。ページング (`resolve`) の元データ。
     */
    val summariesByScenario: Map<String, List<DrugSummary>> = mapOf(
        "default" to summaries,
        "empty" to emptyList(),
    )

    /**
     * 指定シナリオを `page` / `pageSize` でスライスした `DrugListResponse` を返す。
     * `/drugs` ハンドラ (Phase 9-4a) と OpenAPI 例示 (`scenarios`) で共有される。
     *
     * `atcPrefix` を非 null で渡すと、pagination 前に `Drug.atcCode.startsWith(atcPrefix)` で
     * 絞り込む (Phase 9-7a)。`DrugListQuery.regulatoryClasses` を非空で渡すと、
     * `Drug.regulatoryClass` リストが指定値のいずれかを含むものに絞り込む (OR 結合)。
     * `DrugListQuery.routes` を非空で渡すと、`Drug.routeOfAdministration` が指定値の
     * いずれかに一致するものに絞り込む (OR 結合)。`DrugListQuery.dosageForms` を非空で
     * 渡すと、`Drug.dosageForm` が指定値のいずれかに一致するものに絞り込む (OR 結合)。
     * `DrugListQuery.therapeuticCategory` を非 null で渡すと、
     * `DrugSummary.therapeuticCategoryName` が enum の `displayName` に完全一致するものに絞り込む。
     * `DrugListQuery.keyword` を非 null かつ非空白で渡すと、
     * `keywordMatch` (PARTIAL/PREFIX) と `keywordTarget` (GENERIC/BRAND/BOTH) に従って
     * `DrugSearchService.applyKeyword` で絞り込む (Phase 11-10a)。複数指定時は AND 結合。
     * `DrugListQuery.adverseReactionKeyword` を非 null かつ非空白で渡すと、
     * `DrugSearchService.applyAdditionalFilters` で `adverseReactions.serious[].name` および
     * `adverseReactions.other.*` を対象に部分一致で絞り込む (Phase 13-8)。
     * `DrugListQuery.precautionCategories` を非空で渡すと、同じく
     * `DrugSearchService.applyAdditionalFilters` で `precautionsForSpecificPopulations[].category`
     * のいずれかが指定カテゴリ集合に含まれる医薬品のみを残す (OR 結合)。
     * `adverseReactionKeyword` と同時指定時は AND 結合で順次絞り込む (Phase 13-9)。
     * いずれも `null` / 空の場合は従来通り全件を対象とする。
     */
    fun resolve(
        scenario: String,
        page: Int,
        pageSize: Int,
        query: DrugListQuery = DrugListQuery(),
        sortKey: DrugSortKey = DrugSortKey.REVISED_AT_DESC,
    ): DrugListResponse {
        val list = summariesByScenario[scenario] ?: summariesByScenario.values.first()
        val filtered = applyFilters(summaries = list, query = query)
        val sorted = applySort(summaries = filtered, sortKey = sortKey)
        val totalCount = sorted.size
        val totalPages = if (totalCount == 0) 0 else ceil(totalCount.toDouble() / pageSize.toDouble()).toInt()
        val startIndex = (page - 1) * pageSize
        val items = if (startIndex >= totalCount) emptyList() else sorted.drop(n = startIndex).take(n = pageSize)
        return DrugListResponse(
            items = items,
            page = page,
            pageSize = pageSize,
            totalPages = totalPages,
            totalCount = totalCount,
        )
    }

    /**
     * フィルタ済み summary 列を `sortKey` で並び替えて返す。
     *
     * `DrugSearchService.applySort` は `Drug` を入力に取るため、`summary.id` 経由で
     * `allDrugsById` から `Drug` を引いてからソートし、結果を `toSummary()` で再写像する。
     * これにより、ソート結果の DrugSummary フィールドは既存と同一インスタンスからの派生となる。
     */
    private fun applySort(
        summaries: List<DrugSummary>,
        sortKey: DrugSortKey,
    ): List<DrugSummary> {
        val drugs = summaries.mapNotNull { summary -> allDrugsById[summary.id] }
        val sortedDrugs = DrugSearchService.applySort(items = drugs, sort = sortKey)
        return sortedDrugs.map { drug -> drug.toSummary() }
    }

    /**
     * `/drugs` 一覧クエリフィルタを pagination 前に適用する。
     *
     * 複数フィルタが指定された場合は AND 結合 (filter chain) で順次絞り込む。
     * 後続 Phase で更にフィルタを追加する際はここにパラメータを足していく。
     */
    private fun applyFilters(
        summaries: List<DrugSummary>,
        query: DrugListQuery,
    ): List<DrugSummary> {
        var filtered: List<DrugSummary> = summaries
        val atcPrefix = query.atcPrefix
        if (atcPrefix != null) {
            filtered = filtered.filter { summary ->
                allDrugsById[summary.id]?.atcCode?.startsWith(prefix = atcPrefix) == true
            }
        }
        if (query.regulatoryClasses.isNotEmpty()) {
            filtered = filtered.filter { summary ->
                allDrugsById[summary.id]?.regulatoryClass?.any { it in query.regulatoryClasses } == true
            }
        }
        if (query.routes.isNotEmpty()) {
            filtered = filtered.filter { summary ->
                allDrugsById[summary.id]?.routeOfAdministration in query.routes
            }
        }
        if (query.dosageForms.isNotEmpty()) {
            filtered = filtered.filter { summary ->
                allDrugsById[summary.id]?.dosageForm in query.dosageForms
            }
        }
        val therapeuticCategory = query.therapeuticCategory
        if (therapeuticCategory != null) {
            filtered = filtered.filter { summary ->
                summary.therapeuticCategoryName == therapeuticCategory.displayName
            }
        }
        val keyword = query.keyword
        if (!keyword.isNullOrBlank()) {
            val candidateDrugs = filtered.mapNotNull { summary -> allDrugsById[summary.id] }
            val matchedDrugs = DrugSearchService.applyKeyword(
                items = candidateDrugs,
                keyword = keyword,
                match = query.keywordMatch,
                target = query.keywordTarget,
            )
            val matchedIds = matchedDrugs.map { drug -> drug.id }.toSet()
            filtered = filtered.filter { summary -> summary.id in matchedIds }
        }
        val adverseReactionKeyword = query.adverseReactionKeyword
        val precautionCategories = query.precautionCategories
        if (!adverseReactionKeyword.isNullOrBlank() || precautionCategories.isNotEmpty()) {
            val candidateDrugs = filtered.mapNotNull { summary -> allDrugsById[summary.id] }
            val matchedDrugs = DrugSearchService.applyAdditionalFilters(
                items = candidateDrugs,
                adverseReactionKeyword = adverseReactionKeyword,
                precautionCategories = precautionCategories,
            )
            val matchedIds = matchedDrugs.map { drug -> drug.id }.toSet()
            filtered = filtered.filter { summary -> summary.id in matchedIds }
        }
        return filtered
    }

    override val scenarios: Map<String, DrugListResponse> = summariesByScenario.keys.associateWith { scenario ->
        resolve(scenario = scenario, page = 1, pageSize = SearchDefaults.DEFAULT_PAGE_SIZE)
    }

    override val scenarioTitles: Map<String, String> = mapOf(
        "default" to "デフォルト (120件)",
        "empty" to "空レスポンス",
    )

    override fun describeFixture(fixture: DrugListResponse): String =
        "items=${fixture.items.size} of ${fixture.totalCount}"
}
