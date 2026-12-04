package com.carlese.dispensa.app

import android.content.Intent
import com.carlese.dispensa.app.data.AppLanguage
import com.carlese.dispensa.app.data.recipeimport.RecipeImportParser
import com.carlese.dispensa.app.data.recipeimport.SharedRecipeLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecipeImportTest {

    @Test
    fun `parses schema recipe with graph and how-to steps`() {
        val html = """
            <html lang="en"><head>
            <script type="application/ld+json">
            {"@context":"https://schema.org","@graph":[
              {"@type":"WebPage","name":"ignore"},
              {"@type":"Recipe","name":"Tomato pasta","description":"Quick &amp; easy",
               "image":["https://example.com/pasta.jpg"],
               "recipeYield":"4 servings","prepTime":"PT15M","totalTime":"PT30M",
               "inLanguage":"en-GB","recipeCategory":["Main course"],
               "recipeIngredient":["400 g pasta","2 tomatoes"],
               "recipeInstructions":[
                 {"@type":"HowToStep","text":"Boil the pasta."},
                 {"@type":"HowToSection","itemListElement":[
                    {"@type":"HowToStep","text":"Add the tomatoes."}
                 ]}
               ]}
            ]}
            </script></head></html>
        """.trimIndent()

        val recipe = RecipeImportParser.parse(html, "https://example.com/recipe", AppLanguage.IT)

        assertEquals("Tomato pasta", recipe.title)
        assertEquals("Quick & easy", recipe.description)
        assertEquals(15, recipe.prepTimeMinutes)
        assertEquals(4, recipe.servings)
        assertEquals("en", recipe.sourceLanguage)
        assertEquals("SECOND", recipe.dishType)
        assertEquals(listOf("400 g pasta", "2 tomatoes"), recipe.ingredients)
        assertEquals(listOf("Boil the pasta.", "Add the tomatoes."), recipe.steps)
        assertEquals("https://example.com/pasta.jpg", recipe.imageUrl)
    }

    @Test
    fun `accepts cookidoo recipes without public instructions`() {
        val html = """
            <script type="application/ld+json">
            {"@type":"Recipe","name":"Torta","inLanguage":"it-IT",
             "recipeYield":"12 porzioni","prepTime":"PT20M",
             "recipeIngredient":["150 g di cioccolato","4 uova"],
             "recipeCategory":["Prodotti da forno dolci"]}
            </script>
        """.trimIndent()

        val recipe = RecipeImportParser.parse(
            html,
            "https://cookidoo.it/recipes/recipe/it-IT/r1",
            AppLanguage.IT
        )

        assertTrue(recipe.steps.isEmpty())
        assertEquals("DESSERT", recipe.dishType)
        assertEquals("Cookidoo", recipe.sourceName)
        assertEquals(20, recipe.prepTimeMinutes)
        assertEquals(12, recipe.servings)
    }

    @Test
    fun `parses top level json array used by Allrecipes`() {
        val html = """
            <script type="application/ld+json">
            [{"@context":"https://schema.org","@type":["Recipe","NewsArticle"],
              "name":"Apple Cider Chicken","inLanguage":"en-US",
              "recipeYield":"4 servings","prepTime":"PT10M","cookTime":"PT25M",
              "recipeIngredient":["1 tablespoon olive oil","4 chicken thighs"],
              "recipeInstructions":[{"@type":"HowToStep","text":"Cook the chicken."}]}]
            </script>
        """.trimIndent()

        val recipe = RecipeImportParser.parse(html, "https://www.allrecipes.com/recipe", AppLanguage.IT)

        assertEquals("Apple Cider Chicken", recipe.title)
        assertEquals(listOf("1 tablespoon olive oil", "4 chicken thighs"), recipe.ingredients)
        assertEquals(listOf("Cook the chicken."), recipe.steps)
        assertEquals("en", recipe.sourceLanguage)
    }

    @Test
    fun `decodes html fraction entities in ingredients`() {
        val html = """
            <script type="application/ld+json">
            {"@type":"Recipe","name":"Lasagne al forno","inLanguage":"it-IT",
             "recipeYield":"8 porzioni",
             "recipeIngredient":[
               "1 - 1 &frac12; cucchiaino di sale",
               "&frac12; - 1 cucchiaino di pepe nero macinato"
             ]}
            </script>
        """.trimIndent()

        val recipe = RecipeImportParser.parse(
            html,
            "https://cookidoo.it/recipes/recipe/it-IT/r54713",
            AppLanguage.IT
        )

        assertEquals("1 - 1 ½ cucchiaino di sale", recipe.ingredients[0])
        assertEquals("½ - 1 cucchiaino di pepe nero macinato", recipe.ingredients[1])
    }

    @Test
    fun `rejects pages without recipe data`() {
        val error = runCatching {
            RecipeImportParser.parse("<html><body>No recipe</body></html>", "https://example.com", AppLanguage.IT)
        }.exceptionOrNull()
        assertTrue(error is com.carlese.dispensa.app.data.recipeimport.RecipeImportException)
    }

    @Test
    fun `share parser extracts the first url and rejects local hosts`() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "A recipe https://example.com/r/1, enjoy!")
        }
        assertEquals("https://example.com/r/1", SharedRecipeLink.extract(intent))
        assertNull(SharedRecipeLink.sanitize("http://127.0.0.1/recipe"))
        assertNull(SharedRecipeLink.sanitize("http://192.168.1.2/recipe"))
        assertNull(SharedRecipeLink.sanitize("javascript:alert(1)"))
    }
}
