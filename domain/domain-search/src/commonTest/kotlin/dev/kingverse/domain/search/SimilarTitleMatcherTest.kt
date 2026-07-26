package dev.kingverse.domain.search

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SimilarTitleMatcherTest {

    private val matcher = SimilarTitleMatcher()

    @Test
    fun `identical titles are similar`() {
        assertTrue(matcher("solo leveling", "solo leveling"))
    }

    @Test
    fun `a single typo in a long enough title is still similar`() {
        assertTrue(matcher("solo leveling", "solo leveing"))
    }

    @Test
    fun `unrelated titles are not similar`() {
        assertFalse(matcher("one piece", "naruto"))
    }

    @Test
    fun `titles below the minimum length are never fuzzy matched`() {
        // "abc" vs "abd" ne diffère que d'un caractère mais est trop court pour être fiable.
        assertFalse(matcher("abc", "abd"))
    }

    @Test
    fun `titles with very different lengths are not similar`() {
        assertFalse(matcher("one piece", "one piece digital colored comics complete edition"))
    }
}
