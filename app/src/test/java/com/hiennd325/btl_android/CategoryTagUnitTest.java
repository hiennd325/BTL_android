package com.hiennd325.btl_android;

import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.TagItem;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.TaskBackupManager;

import org.junit.Test;

import java.util.Collections;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class CategoryTagUnitTest {

    // ==================== CategoryItem ====================

    @Test
    public void categoryItem_normalizeCode_handlesNullBlankSpecialCharsAndTurkishLocale() {
        assertEquals(Category.OTHERS.name(), CategoryItem.normalizeCode(null));
        assertEquals(Category.OTHERS.name(), CategoryItem.normalizeCode(""));
        assertEquals(Category.OTHERS.name(), CategoryItem.normalizeCode("   "));

        assertEquals("WORK", CategoryItem.normalizeCode("  work "));
        assertEquals("SIDE_PROJECT_1", CategoryItem.normalizeCode("side-project 1"));
        assertEquals("CUSTOM_A_B_", CategoryItem.normalizeCode("custom@a!b#"));

        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("tr", "TR"));
            assertEquals("FITNESS_IDEAS", CategoryItem.normalizeCode("fitness ideas"));
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    public void categoryItem_normalizeColorHex_acceptsValid6And8DigitHexAndFallsBackSafely() {
        assertEquals(CategoryItem.DEFAULT_COLOR_OTHERS, CategoryItem.normalizeColorHex(null));
        assertEquals(CategoryItem.DEFAULT_COLOR_OTHERS, CategoryItem.normalizeColorHex(""));
        assertEquals(CategoryItem.DEFAULT_COLOR_OTHERS, CategoryItem.normalizeColorHex("5686F5"));
        assertEquals(CategoryItem.DEFAULT_COLOR_OTHERS, CategoryItem.normalizeColorHex("#12345"));
        assertEquals(CategoryItem.DEFAULT_COLOR_OTHERS, CategoryItem.normalizeColorHex("#1234567"));
        assertEquals(CategoryItem.DEFAULT_COLOR_OTHERS, CategoryItem.normalizeColorHex("#GGGGGG"));
        assertEquals(CategoryItem.DEFAULT_COLOR_OTHERS, CategoryItem.normalizeColorHex("red"));

        assertEquals("#5DB075", CategoryItem.normalizeColorHex("  #5db075 "));
        assertEquals("#805686F5", CategoryItem.normalizeColorHex("#805686f5"));
    }

    @Test
    public void categoryItem_normalizeIconKey_mapsKnownKeysAndDefaultsToFolder() {
        assertEquals(CategoryItem.ICON_FOLDER, CategoryItem.normalizeIconKey(null));
        assertEquals(CategoryItem.ICON_FOLDER, CategoryItem.normalizeIconKey(""));
        assertEquals(CategoryItem.ICON_FOLDER, CategoryItem.normalizeIconKey("unknown_icon"));
        assertEquals(CategoryItem.ICON_HEART, CategoryItem.normalizeIconKey("  HEART "));
        assertEquals(CategoryItem.ICON_WORK, CategoryItem.normalizeIconKey("Work"));
        assertEquals(CategoryItem.ICON_MENTAL, CategoryItem.normalizeIconKey("mental"));
        assertEquals(CategoryItem.ICON_FOLDER, CategoryItem.normalizeIconKey("FOLDER"));
    }

    @Test
    public void categoryItem_toBuiltInCategoryOrNull_matchesBuiltInsAndReturnsNullForCustom() {
        assertEquals(Category.HEALTH, new CategoryItem(1, "health", "Health", "#5686F5", "heart", true, 0).toBuiltInCategoryOrNull());
        assertEquals(Category.WORK, new CategoryItem(2, "WORK", "Work", "#5DB075", "work", true, 1).toBuiltInCategoryOrNull());
        assertEquals(Category.MENTAL_HEALTH, new CategoryItem(3, "mental_health", "Mental", "#9B51E0", "mental", true, 2).toBuiltInCategoryOrNull());
        assertEquals(Category.OTHERS, new CategoryItem(4, "OTHERS", "Others", "#8C8C8C", "folder", true, 3).toBuiltInCategoryOrNull());
        assertNull(new CategoryItem(5, "CUSTOM_STUDY", "Study", "#FF5722", "folder", false, 4).toBuiltInCategoryOrNull());
    }

    @Test
    public void categoryItem_defaultColorAndIconFor_mapsAllCategoriesAndNull() {
        assertEquals(CategoryItem.DEFAULT_COLOR_HEALTH, CategoryItem.defaultColorFor(Category.HEALTH));
        assertEquals(CategoryItem.DEFAULT_COLOR_WORK, CategoryItem.defaultColorFor(Category.WORK));
        assertEquals(CategoryItem.DEFAULT_COLOR_MENTAL, CategoryItem.defaultColorFor(Category.MENTAL_HEALTH));
        assertEquals(CategoryItem.DEFAULT_COLOR_OTHERS, CategoryItem.defaultColorFor(Category.OTHERS));
        assertEquals(CategoryItem.DEFAULT_COLOR_OTHERS, CategoryItem.defaultColorFor(null));

        assertEquals(CategoryItem.ICON_HEART, CategoryItem.defaultIconFor(Category.HEALTH));
        assertEquals(CategoryItem.ICON_WORK, CategoryItem.defaultIconFor(Category.WORK));
        assertEquals(CategoryItem.ICON_MENTAL, CategoryItem.defaultIconFor(Category.MENTAL_HEALTH));
        assertEquals(CategoryItem.ICON_FOLDER, CategoryItem.defaultIconFor(Category.OTHERS));
        assertEquals(CategoryItem.ICON_FOLDER, CategoryItem.defaultIconFor(null));
    }

    @Test
    public void categoryItem_defaultsAndSetters_normalizeFields() {
        CategoryItem def = new CategoryItem();
        assertEquals(Category.OTHERS.name(), def.getCode());
        assertEquals(Category.OTHERS.getDisplayName(), def.getName());
        assertEquals(CategoryItem.DEFAULT_COLOR_OTHERS, def.getColorHex());
        assertEquals(CategoryItem.ICON_FOLDER, def.getIconKey());
        assertFalse(def.isDefault());
        assertEquals(0, def.getSortOrder());

        def.setId(42L);
        def.setCode("  my-cat ");
        def.setName("  My Category  ");
        def.setColorHex("#abcdef");
        def.setIconKey("WORK");
        def.setDefault(true);
        def.setSortOrder(7);

        assertEquals(42L, def.getId());
        assertEquals("MY_CAT", def.getCode());
        assertEquals("My Category", def.getName());
        assertEquals("#ABCDEF", def.getColorHex());
        assertEquals(CategoryItem.ICON_WORK, def.getIconKey());
        assertTrue(def.isDefault());
        assertEquals(7, def.getSortOrder());

        def.setName(null);
        assertEquals("", def.getName());
    }

    // ==================== TagItem ====================

    @Test
    public void tagItem_defaultsAndColorNormalization() {
        TagItem def = new TagItem();
        assertEquals(0L, def.getId());
        assertEquals("", def.getName());
        assertEquals(TagItem.DEFAULT_COLOR_HEX, def.getColorHex());
        assertEquals(0, def.getTaskCount());

        TagItem custom = new TagItem(10L, "  urgent  ", "#ff7043", 5);
        assertEquals(10L, custom.getId());
        assertEquals("urgent", custom.getName());
        assertEquals("#FF7043", custom.getColorHex());
        assertEquals(5, custom.getTaskCount());

        TagItem nullColorAndNegCount = new TagItem(11L, null, null, -4);
        assertEquals("", nullColorAndNegCount.getName());
        assertEquals(TagItem.DEFAULT_COLOR_HEX, nullColorAndNegCount.getColorHex());
        assertEquals(0, nullColorAndNegCount.getTaskCount());

        TagItem invalidColor = new TagItem(12L, "study", "not-a-color");
        assertEquals(CategoryItem.DEFAULT_COLOR_OTHERS, invalidColor.getColorHex());
        assertEquals(0, invalidColor.getTaskCount());

        invalidColor.setColorHex(null);
        assertEquals(TagItem.DEFAULT_COLOR_HEX, invalidColor.getColorHex());
        invalidColor.setColorHex("#12ab34");
        assertEquals("#12AB34", invalidColor.getColorHex());
        invalidColor.setTaskCount(-10);
        assertEquals(0, invalidColor.getTaskCount());
        invalidColor.setName("  focus ");
        assertEquals("focus", invalidColor.getName());
    }

    // ==================== Task Dynamic Category Fields ====================

    @Test
    public void task_setCategoryCode_normalizesAndMapsBuiltInOrOthers() {
        Task task = new Task();
        assertEquals(Category.OTHERS.name(), task.getCategoryCode());
        assertEquals(0L, task.getCategoryId());
        assertNull(task.getCategoryName());
        assertNull(task.getCategoryColorHex());

        task.setCategoryCode("  work ");
        assertEquals("WORK", task.getCategoryCode());
        assertEquals(Category.WORK, task.getCategory());

        task.setCategoryCode("custom-finance");
        assertEquals("CUSTOM_FINANCE", task.getCategoryCode());
        assertEquals(Category.OTHERS, task.getCategory());

        task.setCategoryCode("   ");
        assertEquals(Category.OTHERS.name(), task.getCategoryCode());
        assertEquals(Category.OTHERS, task.getCategory());

        task.setCategoryCode(null);
        assertEquals(Category.OTHERS.name(), task.getCategoryCode());
        assertEquals(Category.OTHERS, task.getCategory());
    }

    @Test
    public void task_applyCategoryItem_andSetCategory_resetCustomOverrides() {
        Task task = new Task(1L, "Budget Review", Category.WORK, "2026-12-20", 9, 1, false);
        CategoryItem customCat = new CategoryItem(
                99L, "CUSTOM_FINANCE", "Tài chính", "#E91E63", CategoryItem.ICON_FOLDER, false, 5);

        task.applyCategoryItem(customCat);
        assertEquals(99L, task.getCategoryId());
        assertEquals("CUSTOM_FINANCE", task.getCategoryCode());
        assertEquals("Tài chính", task.getCategoryName());
        assertEquals("#E91E63", task.getCategoryColorHex());
        assertEquals(Category.OTHERS, task.getCategory());

        // setCategory must reset custom category overrides
        task.setCategory(Category.HEALTH);
        assertEquals(Category.HEALTH, task.getCategory());
        assertEquals("HEALTH", task.getCategoryCode());
        assertEquals(0L, task.getCategoryId());
        assertNull(task.getCategoryName());
        assertNull(task.getCategoryColorHex());

        // applyCategoryItem(null) resets safely to OTHERS
        task.applyCategoryItem(customCat);
        task.applyCategoryItem(null);
        assertEquals(Category.OTHERS, task.getCategory());
        assertEquals("OTHERS", task.getCategoryCode());
        assertEquals(0L, task.getCategoryId());
        assertNull(task.getCategoryName());
        assertNull(task.getCategoryColorHex());
    }

    // ==================== TaskBackupManager.BackupPayload ====================

    @Test
    public void backupPayload_defaultsNullListsToEmpty() {
        TaskBackupManager.BackupPayload empty = new TaskBackupManager.BackupPayload(null, null, null);
        assertNotNull(empty.categories);
        assertNotNull(empty.tags);
        assertNotNull(empty.tasks);
        assertTrue(empty.categories.isEmpty());
        assertTrue(empty.tags.isEmpty());
        assertTrue(empty.tasks.isEmpty());

        CategoryItem cat = new CategoryItem(1L, "CUSTOM_STUDY", "Study", "#FF9800", "folder", false, 4);
        TagItem tag = new TagItem(1L, "exam", "#2196F3", 1);
        Task task = new Task(1L, "Review", Category.OTHERS, "2026-12-20", 10, 1, false);
        task.applyCategoryItem(cat);

        TaskBackupManager.BackupPayload populated = new TaskBackupManager.BackupPayload(
                Collections.singletonList(cat),
                Collections.singletonList(tag),
                Collections.singletonList(task));
        assertEquals(1, populated.categories.size());
        assertEquals(1, populated.tags.size());
        assertEquals(1, populated.tasks.size());
        assertEquals("CUSTOM_STUDY", populated.tasks.get(0).getCategoryCode());
    }

    // Note: TaskBackupManager.serializeBackupToJson / parseBackupFromJson (v2 round-trip and v1
    // backward compatibility) are tested in DatabaseHelperInstrumentedTest because org.json is
    // stubbed on the JVM without Robolectric or an org.json dependency in app/build.gradle.kts.
}
