package dev.prasad.ctdou.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

/**
 * Native HTML Content Renderer (sd_newsfeed.pdf Section 4, Figure 3.9).
 *
 * - Sanitizes unsafe tags/attributes (<script>, <style>, <iframe>, event handlers, javascript: links).
 * - Memoizes parsed AnnotatedString with remember(html) to avoid jank during LazyColumn scrolling.
 * - Supports headings (h1-h3), bold, italic, underline, code, blockquote, lists, paragraphs, and links.
 */
@Composable
fun NativeHtmlText(
    html: String,
    modifier: Modifier = Modifier,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    codeBackground: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    val annotatedString = remember(html, linkColor, codeBackground) {
        parseHtmlToAnnotatedString(
            rawHtml = html,
            linkColor = linkColor,
            codeBackground = codeBackground
        )
    }
    Text(
        text = annotatedString,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

/**
 * Strips script/style/iframe blocks and blocks unsafe URL schemes (sd_newsfeed.pdf p. 43-44).
 */
fun sanitizeHtml(rawHtml: String): String {
    var clean = rawHtml
    // Remove dangerous container elements and their contents
    clean = Regex(
        pattern = "<(script|style|iframe|object|embed)[^>]*>.*?</\\1>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    ).replace(clean, "")
    // Remove self-closing/unclosed dangerous tags
    clean = Regex(
        pattern = "<(script|style|iframe|object|embed)[^>]*/?>",
        options = setOf(RegexOption.IGNORE_CASE)
    ).replace(clean, "")
    // Strip inline event handlers like onclick="..."
    clean = Regex(
        pattern = "\\s+on[a-z]+\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)",
        options = setOf(RegexOption.IGNORE_CASE)
    ).replace(clean, "")
    return clean
}

private val HREF_REGEX = Regex("href\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
private val TAG_OR_TEXT_REGEX = Regex("(<[^>]+>|[^<]+)")

fun parseHtmlToAnnotatedString(
    rawHtml: String,
    linkColor: Color = Color(0xFF1A73E8),
    codeBackground: Color = Color(0x14000000)
): AnnotatedString {
    val sanitized = sanitizeHtml(rawHtml)
    return buildAnnotatedString {
        var boldDepth = 0
        var italicDepth = 0
        var underlineDepth = 0
        var codeDepth = 0
        var headingLevel = 0
        var blockquoteDepth = 0
        var activeLinkUrl: String? = null
        var hasContent = false

        fun ensureNewline(count: Int) {
            if (!hasContent) return
            val trailingNewlines = toString().takeLastWhile { it == '\n' }.length
            repeat((count - trailingNewlines).coerceAtLeast(0)) {
                append('\n')
            }
        }

        for (match in TAG_OR_TEXT_REGEX.findAll(sanitized)) {
            val token = match.value
            if (token.startsWith("<")) {
                val lower = token.lowercase().trim()
                val isClosing = lower.startsWith("</")
                val tagName = lower
                    .removePrefix("</")
                    .removePrefix("<")
                    .takeWhile { it.isLetterOrDigit() }

                when (tagName) {
                    "b", "strong" -> boldDepth = if (isClosing) (boldDepth - 1).coerceAtLeast(0) else boldDepth + 1
                    "i", "em" -> italicDepth = if (isClosing) (italicDepth - 1).coerceAtLeast(0) else italicDepth + 1
                    "u" -> underlineDepth = if (isClosing) (underlineDepth - 1).coerceAtLeast(0) else underlineDepth + 1
                    "code" -> codeDepth = if (isClosing) (codeDepth - 1).coerceAtLeast(0) else codeDepth + 1
                    "h1", "h2", "h3" -> {
                        if (isClosing) {
                            headingLevel = 0
                            ensureNewline(2)
                        } else {
                            ensureNewline(2)
                            headingLevel = tagName.drop(1).toIntOrNull() ?: 2
                        }
                    }
                    "blockquote" -> {
                        if (isClosing) {
                            blockquoteDepth = (blockquoteDepth - 1).coerceAtLeast(0)
                            ensureNewline(2)
                        } else {
                            blockquoteDepth++
                            ensureNewline(2)
                            append("▎ ")
                            hasContent = true
                        }
                    }
                    "p" -> ensureNewline(2)
                    "br" -> {
                        append('\n')
                        hasContent = true
                    }
                    "ul", "ol" -> ensureNewline(if (isClosing) 2 else 1)
                    "li" -> {
                        if (!isClosing) {
                            ensureNewline(1)
                            append("• ")
                            hasContent = true
                        }
                    }
                    "a" -> {
                        if (isClosing) {
                            activeLinkUrl = null
                        } else {
                            val candidate = HREF_REGEX.find(token)?.groupValues?.getOrNull(1)?.trim()
                            activeLinkUrl = candidate?.takeIf { isSafeUrl(it) }
                        }
                    }
                }
            } else {
                val decoded = decodeHtmlEntities(token)
                // Collapse pure whitespace between block tags
                if (decoded.isBlank() && (!hasContent || toString().endsWith("\n"))) continue

                val style = SpanStyle(
                    color = when {
                        activeLinkUrl != null -> linkColor
                        else -> Color.Unspecified
                    },
                    fontWeight = when {
                        boldDepth > 0 || headingLevel > 0 -> FontWeight.Bold
                        else -> FontWeight.Normal
                    },
                    fontStyle = when {
                        italicDepth > 0 || blockquoteDepth > 0 -> FontStyle.Italic
                        else -> FontStyle.Normal
                    },
                    textDecoration = when {
                        underlineDepth > 0 || activeLinkUrl != null -> TextDecoration.Underline
                        else -> TextDecoration.None
                    },
                    fontFamily = if (codeDepth > 0) FontFamily.Monospace else null,
                    background = if (codeDepth > 0) codeBackground else Color.Unspecified,
                    fontSize = when (headingLevel) {
                        1 -> 20.sp
                        2 -> 18.sp
                        3 -> 16.sp
                        else -> 14.sp
                    }
                )

                val url = activeLinkUrl
                if (url != null) {
                    val start = length
                    withStyle(style) {
                        append(decoded)
                    }
                    addLink(
                        url = LinkAnnotation.Url(
                            url = url,
                            styles = TextLinkStyles(style = style)
                        ),
                        start = start,
                        end = length
                    )
                } else {
                    withStyle(style) {
                        append(decoded)
                    }
                }
                if (decoded.isNotBlank()) {
                    hasContent = true
                }
            }
        }
    }
}

private fun isSafeUrl(url: String): Boolean {
    val lower = url.lowercase()
    return lower.startsWith("https://") || lower.startsWith("http://")
}

private fun decodeHtmlEntities(text: String): String =
    text.replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")

/**
 * Helper used by the Create Post rich-text editor (sd_newsfeed.pdf Figure 3.9 HTML Encoder).
 */
object HtmlEncoder {
    fun wrapTag(current: String, tag: String, sampleText: String): String {
        val addition = "<$tag>$sampleText</$tag>"
        return if (current.isBlank()) addition else "$current $addition"
    }

    fun appendLineTag(current: String, tag: String, sampleText: String): String {
        val addition = "<$tag>$sampleText</$tag>"
        return if (current.isBlank()) addition else "$current\n$addition"
    }

    fun appendLink(current: String, label: String, url: String): String {
        val safeUrl = url.trim().takeIf { isSafeUrl(it) } ?: "https://www.nasa.gov"
        val link = "<a href=\"$safeUrl\">$label</a>"
        return if (current.isBlank()) link else "$current $link"
    }

    fun appendBullet(current: String, item: String): String {
        val bullet = "<li>$item</li>"
        return when {
            current.isBlank() -> "<ul>\n$bullet\n</ul>"
            current.contains("</ul>", ignoreCase = true) -> {
                val idx = current.lastIndexOf("</ul>", ignoreCase = true)
                current.substring(0, idx) + "$bullet\n</ul>"
            }
            else -> "$current\n<ul>\n$bullet\n</ul>"
        }
    }
}
