package com.example

import com.example.data.storage.FormatUtils
import com.example.i18n.getStrings
import com.example.model.AppLanguage
import com.example.model.FileItem
import com.example.model.SocialLinks
import com.example.model.SortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun bilingualStringsReturnBothEnglishAndBengali() {
        val en = getStrings(AppLanguage.ENGLISH)
        val bn = getStrings(AppLanguage.BENGALI)
        assertEquals("Narsingdi File Manager", en.appTitle)
        assertEquals("নরসিংদী ফাইল ম্যানেজার", bn.appTitle)
        assertTrue(bn.recycleBin.isNotBlank())
        assertTrue(bn.safeCleaner.isNotBlank())
        assertTrue(bn.storageAnalyzer.isNotBlank())
    }

    @Test
    fun socialLinksDefaultsMatchExactUrls() {
        val defaults = SocialLinks()
        assertEquals("https://www.youtube.com/@PixellabMamunNarsingdi", defaults.youtubeUrl)
        assertEquals("https://t.me/nntelecom790", defaults.telegramUrl)
        assertEquals("https://wa.me/8801846111528", defaults.whatsappUrl)
        assertEquals(
            "https://www.tiktok.com/@jk.mamun.narsingdi?_r=1&_t=ZS-9CCGa6OxRe4",
            defaults.tiktokUrl
        )
    }

    @Test
    fun formatUtilsSortsFoldersFirstAndFormatsSizes() {
        assertEquals("0 B", FormatUtils.formatFileSize(0L))
        assertEquals("1.00 KB", FormatUtils.formatFileSize(1024L))
        assertEquals("pdf", FormatUtils.getExtension("document.PDF"))
        assertTrue(FormatUtils.isDocumentExt("pdf"))
        assertTrue(FormatUtils.isArchiveExt("zip"))
        assertTrue(FormatUtils.isApkExt("apk"))

        val items = listOf(
            FileItem(
                id = "1",
                name = "zeta.txt",
                path = "/zeta.txt",
                isDirectory = false,
                sizeBytes = 100L,
                lastModifiedMillis = 1000L,
                mimeType = "text/plain",
                extension = "txt"
            ),
            FileItem(
                id = "2",
                name = "AlphaFolder",
                path = "/AlphaFolder",
                isDirectory = true,
                sizeBytes = 0L,
                lastModifiedMillis = 500L,
                mimeType = "inode/directory"
            ),
            FileItem(
                id = "3",
                name = "big.mp4",
                path = "/big.mp4",
                isDirectory = false,
                sizeBytes = 5000L,
                lastModifiedMillis = 2000L,
                mimeType = "video/mp4",
                extension = "mp4"
            )
        )

        val byName = FormatUtils.sortFileItems(items, SortOption.NAME_ASC)
        assertEquals("AlphaFolder", byName[0].name)
        assertEquals("big.mp4", byName[1].name)

        val bySizeDesc = FormatUtils.sortFileItems(items, SortOption.SIZE_DESC)
        assertEquals("AlphaFolder", bySizeDesc[0].name)
        assertEquals("big.mp4", bySizeDesc[1].name)
    }
}
