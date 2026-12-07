package dev.skriva.editor

import kotlinx.coroutines.runBlocking
import platform.Foundation.NSError
import platform.Foundation.NSItemProvider
import platform.Foundation.NSItemProviderRepresentationVisibilityAll
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse

class PastedItemTest {

    @Test
    fun GIVEN_a_file_already_at_the_path_WHEN_the_pasted_file_cannot_be_loaded_THEN_the_file_is_left_as_it_was() = runBlocking {
        val path = newTestFile()
        writeTestFile(path = path, bytes = byteArrayOf(9, 9))
        val provider = NSItemProvider()
        provider.registerFileRepresentationForTypeIdentifier(
            typeIdentifier = "public.png",
            fileOptions = 0,
            visibility = NSItemProviderRepresentationVisibilityAll,
            loadHandler = { completion ->
                completion?.invoke(null, false, NSError.errorWithDomain(domain = "test", code = 1, userInfo = null))
                null
            },
        )

        val copied = provider.copied(type = "public.png", path = path)

        assertFalse(copied)
        assertContentEquals(byteArrayOf(9, 9), testFileBytes(path))
    }
}
