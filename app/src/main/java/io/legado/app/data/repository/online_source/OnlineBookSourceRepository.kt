package io.legado.app.data.repository.online_source

import io.legado.app.data.appDb
import io.legado.app.data.entities.BookSource
import io.legado.app.domain.model.OnlineBookSourceItem
import io.legado.app.domain.model.OnlineSourceCollectionItem
import io.legado.app.help.http.newCallStrResponse
import io.legado.app.help.http.okHttpClient
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.fromJsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.net.URLEncoder

class OnlineBookSourceRepository {

    suspend fun searchYckceo(
        query: String = "",
        page: Int = 1,
        category: String = "ALL",
    ): List<OnlineBookSourceItem> = withContext(Dispatchers.IO) {
        val encodedQuery = if (query.isNotBlank()) URLEncoder.encode(query.trim(), "UTF-8") else ""
        val categoryParam = when (category) {
            "EXPLORE" -> "&faxian=1"
            "SEARCH" -> "&sousuo=1"
            "COMIC" -> "&tu=1"
            "AUDIO" -> "&shengyin=1"
            else -> ""
        }
        val url = if (encodedQuery.isNotBlank()) {
            "https://www.yckceo.com/yuedu/shuyuan/index.html?page=$page&keys=$encodedQuery&order1=time&order2=1$categoryParam"
        } else {
            "https://www.yckceo.com/yuedu/shuyuan/index.html?page=$page&order1=time&order2=1$categoryParam"
        }

        val html = try {
            okHttpClient.newBuilder()
                .connectTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
                .build()
                .newCallStrResponse {
                    url(url)
                    header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    header("Referer", "https://www.yckceo.com/yuedu/shuyuan/index.html")
                }.body ?: throw java.io.IOException("Máy chủ YCKCEO không trả về dữ liệu")
        } catch (e: Throwable) {
            throw java.io.IOException("Không thể kết nối đến máy chủ YCKCEO (${e.localizedMessage ?: "Hết thời gian chờ"}). Máy chủ hiện đang bảo trì hoặc mạng bị gián đoạn.", e)
        }

        parseYckceoHtml(html)
    }

    internal fun parseYckceoHtml(html: String): List<OnlineBookSourceItem> {
        val doc = Jsoup.parse(html)
        val items = mutableListOf<OnlineBookSourceItem>()
        val elements = doc.select(".ylist, .list_item, div[class*='ylist']")
        for (el in elements) {
            val titleLink = el.selectFirst("h2 a, a[href*='/yuedu/shuyuan/']") ?: continue
            val href = titleLink.attr("href")
            val id = el.selectFirst("input[name*='ids']")?.attr("value")?.trim()
                ?.takeIf(String::isNotBlank)
                ?: Regex("""(?:id/|shuyuan/)(\d+)""").find(href)?.groupValues?.get(1)
                ?: Regex("""(\d+)\.html""").find(href)?.groupValues?.get(1)
                ?: continue

            val fullText = titleLink.text().trim()
            val urlRegex = Regex("""https?://[^\s<>"']+""")
            val urlMatch = urlRegex.find(fullText)
            val originUrl = urlMatch?.value ?: ""
            val name = (if (originUrl.isNotBlank()) {
                fullText.replace(originUrl, "").trim()
            } else {
                fullText
            }).ifBlank { fullText.ifBlank { "Nguồn #$id" } }

            val badgesText = el.select(".layui-badge-rim, span").text()
            val text = el.text()
            val isVersion3 = badgesText.contains("3.X") || badgesText.contains("3.") || text.contains("3.X")
            val hasExplore = badgesText.contains("发") || badgesText.contains("发现")
            val hasSearch = badgesText.contains("搜") || badgesText.contains("搜索")
            val hasImage = badgesText.contains("图") || badgesText.contains("图片")
            val hasAudio = badgesText.contains("声") || badgesText.contains("音频")

            val author = el.select(".layui-font-red, [title*='UID'], span:contains(用户)").firstOrNull()
                ?.text()
                ?.replace("用户:", "")
                ?.replace("用户：", "")
                ?.trim()

            val downloadCount = el.select(".layui-font-purple, span:contains(下载)").firstOrNull()
                ?.text()
                ?.replace("下载:", "")
                ?.replace("下载：", "")
                ?.trim()

            val updateTime = el.selectFirst("p.m-right, .m-right")?.text()?.trim()

            val downloadUrl = "https://www.yckceo.com/yuedu/shuyuan/json/id/$id.json"

            items.add(
                OnlineBookSourceItem(
                    id = "yckceo:$id",
                    name = name,
                    originUrl = originUrl,
                    author = author,
                    updateTime = updateTime,
                    downloadCount = downloadCount,
                    isVersion3 = isVersion3,
                    hasExplore = hasExplore,
                    hasSearch = hasSearch,
                    hasImage = hasImage,
                    hasAudio = hasAudio,
                    downloadUrl = downloadUrl,
                )
            )
        }
        return items
    }

    suspend fun getMiaoGongZiBundles(): List<OnlineSourceCollectionItem> = withContext(Dispatchers.IO) {
        listOf(
            OnlineSourceCollectionItem(
                title = "喵公子 1886 优选全能书源",
                description = "Kho nguồn chất lượng cao tổng hợp từ Miao Gong Zi, duy trì cập nhật thường xuyên, lọc sạch quảng cáo.",
                sourceCount = 1886,
                updateTime = "2026-10",
                downloadUrl = "https://raw.githubusercontent.com/mgz0227/yuedushuyuan/master/1886shuyuan.json",
                author = "喵公子 (Miao Gong Zi)",
            ),
            OnlineSourceCollectionItem(
                title = "喵公子 3400+ 全量书源",
                description = "Bộ sưu tập đồ sộ bao phủ toàn bộ thể loại truyện chữ, tiểu thuyết mạng, tiên hiệp, đô thị.",
                sourceCount = 3400,
                updateTime = "2026-10",
                downloadUrl = "https://raw.githubusercontent.com/mgz0227/yuedushuyuan/master/3400shuyuan.json",
                author = "喵公子",
            ),
            OnlineSourceCollectionItem(
                title = "喵公子 1071 精选书源",
                description = "Nguồn tuyển chọn kỹ lưỡng, độ ổn định cực cao, parse mục lục và nội dung chuẩn xác.",
                sourceCount = 1071,
                updateTime = "2026-10",
                downloadUrl = "https://raw.githubusercontent.com/mgz0227/yuedushuyuan/master/1071shuyuan.json",
                author = "喵公子",
            ),
            OnlineSourceCollectionItem(
                title = "喵公子 1517 常用书源",
                description = "Tổng hợp các nguồn có trang Khám phá (Discovery) phong phú, phân loại bảng xếp hạng chi tiết.",
                sourceCount = 1517,
                updateTime = "2026-10",
                downloadUrl = "https://raw.githubusercontent.com/mgz0227/yuedushuyuan/master/1517shuyuan.json",
                author = "喵公子",
            ),
            OnlineSourceCollectionItem(
                title = "喵公子 聚合API优质源 (番茄/七猫...)",
                description = "Gói nguồn chuyên khai thác API chính hãng, tốc độ tải nhanh như chớp, đầy đủ phân trang.",
                sourceCount = 260,
                updateTime = "2026-10",
                downloadUrl = "https://raw.githubusercontent.com/mgz0227/yuedushuyuan/master/hffsy1227.json",
                author = "喵公子",
            ),
            OnlineSourceCollectionItem(
                title = "XIU2 精品书源 (Toàn diện)",
                description = "Nguồn truyện chất lượng cao số 1 cộng đồng Legado, tốc độ tải nhanh, hỗ trợ đầy đủ tìm kiếm và khám phá.",
                sourceCount = 360,
                updateTime = "2026-10",
                downloadUrl = "https://raw.githubusercontent.com/XIU2/Yuedu/master/shuyuan",
                author = "XIU2",
            )
        )
    }

    suspend fun importFromUrl(url: String): Int = withContext(Dispatchers.IO) {
        val candidateUrls = if (url.startsWith("https://raw.githubusercontent.com/")) {
            listOf(
                url,
                "https://gh-proxy.com/$url",
                "https://ghproxy.net/$url",
                url.replace("raw.githubusercontent.com", "raw.gitmirror.com")
            )
        } else {
            listOf(url)
        }

        var lastError: Throwable? = null
        for (targetUrl in candidateUrls) {
            try {
                val json = okHttpClient.newCallStrResponse {
                    url(targetUrl)
                    header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    if (targetUrl.contains("yckceo.com")) {
                        header("Referer", "https://www.yckceo.com/")
                    }
                }.body
                if (!json.isNullOrBlank()) {
                    return@withContext importFromJson(json)
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }

        throw IllegalStateException(
            "Không nhận được dữ liệu từ máy chủ: ${lastError?.localizedMessage ?: "Kết nối thất bại"}"
        )
    }

    suspend fun importFromJson(jsonStr: String): Int = withContext(Dispatchers.IO) {
        val trimmed = jsonStr.removePrefix("\uFEFF").trim()
        val sources = when {
            trimmed.startsWith("[") -> {
                GSON.fromJsonArray<BookSource>(trimmed).getOrThrow()
            }
            trimmed.startsWith("{") -> {
                val singleResult = GSON.fromJsonObject<BookSource>(trimmed)
                if (singleResult.isSuccess && !singleResult.getOrThrow().bookSourceUrl.isNullOrBlank()) {
                    listOf(singleResult.getOrThrow())
                } else {
                    // Try to unwrap if inside {"data": [...]} or {"sources": [...]}
                    val root = org.json.JSONObject(trimmed)
                    val array = root.optJSONArray("data") ?: root.optJSONArray("sources") ?: root.optJSONArray("list")
                    if (array != null) {
                        GSON.fromJsonArray<BookSource>(array.toString()).getOrThrow()
                    } else {
                        listOf(singleResult.getOrThrow())
                    }
                }
            }
            else -> throw IllegalArgumentException("Dữ liệu không phải JSON nguồn truyện hợp lệ")
        }

        val validSources = sources.filter { it.bookSourceUrl.isNotBlank() }
        if (validSources.isEmpty()) {
            throw IllegalArgumentException("Không tìm thấy nguồn truyện hợp lệ trong dữ liệu")
        }

        appDb.bookSourceDao.insert(*validSources.toTypedArray())
        validSources.size
    }
}
