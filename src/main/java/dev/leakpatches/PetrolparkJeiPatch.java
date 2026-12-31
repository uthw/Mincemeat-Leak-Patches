package dev.leakpatches;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;

/**
 * Fixes Petrolpark's JEI reload leak: {@code PetrolparkJEI.registerCategories} calls
 * {@code loadCategories()} before updating {@code PetrolparkCategoryBuilder.helpers}, so each
 * reload captures the previous {@code IJeiHelpers} into {@code DecayingItemCategory.helpers} and
 * {@code ManualOnlyCategory.helpers}, forming an unbounded linked chain of every historical
 * {@code JeiHelpers} (and its entire {@code IngredientManager} / {@code ItemStack} tree).
 *
 * <p>Also removes stale categories from {@code ITickableCategory.TICKING_CATEGORIES} on reload
 * and clears static references on disconnect so the final {@code JeiHelpers} can be collected.
 */
public final class PetrolparkJeiPatch {
    private static final String PETROLPARK_JEI = "com.petrolpark.compat.jei.PetrolparkJEI";
    private static final String CATEGORY_BUILDER = "com.petrolpark.compat.jei.category.builder.PetrolparkCategoryBuilder";
    private static final String TICKABLE_CATEGORY = "com.petrolpark.compat.jei.category.ITickableCategory";
    private static final Reflect.Patch PATCH = new Reflect.Patch("petrolpark", "Petrolpark JEI helpers");

    private PetrolparkJeiPatch() {}

    /** Called at HEAD of {@code PetrolparkJEI.registerCategories(IRecipeCategoryRegistration)}. */
    public static void beforeRegisterCategories(Object registration) {
        PATCH.run(() -> {
            removeTickingCategories();
            if (registration == null) return;
            Method getJeiHelpers = registration.getClass().getMethod("getJeiHelpers");
            Object helpers = getJeiHelpers.invoke(registration);
            Class<?> builderCls = Reflect.type(CATEGORY_BUILDER);
            Reflect.field(builderCls, "helpers").set(null, helpers);
        });
    }

    /** Called on the render thread when disconnecting from a world. */
    static void clearStaticRefs() {
        PATCH.run(() -> {
            Class<?> jeiCls = Class.forName(PETROLPARK_JEI, false, PetrolparkJeiPatch.class.getClassLoader());
            if (UnsafeAccess.isInitialized(jeiCls)) {
                Field allCatsField = Reflect.field(jeiCls, "ALL_CATEGORIES");
                Object allCatsObj = allCatsField.get(null);
                if (allCatsObj instanceof List<?> allCats) {
                    removeFromTickingCategories(allCats);
                    allCats.clear();
                }
            }
            Class<?> builderCls = Class.forName(CATEGORY_BUILDER, false, PetrolparkJeiPatch.class.getClassLoader());
            if (UnsafeAccess.isInitialized(builderCls)) {
                Reflect.field(builderCls, "helpers").set(null, null);
            }
        });
    }

    private static void removeTickingCategories() throws ReflectiveOperationException {
        Class<?> jeiCls = Class.forName(PETROLPARK_JEI, false, PetrolparkJeiPatch.class.getClassLoader());
        if (!UnsafeAccess.isInitialized(jeiCls)) return;
        Object allCatsObj = Reflect.field(jeiCls, "ALL_CATEGORIES").get(null);
        if (allCatsObj instanceof List<?> allCats && !allCats.isEmpty()) {
            removeFromTickingCategories(allCats);
        }
    }

    private static void removeFromTickingCategories(List<?> categories) throws ReflectiveOperationException {
        Class<?> tickableCls = Class.forName(TICKABLE_CATEGORY, false, PetrolparkJeiPatch.class.getClassLoader());
        if (!UnsafeAccess.isInitialized(tickableCls)) return;
        Object tickingObj = Reflect.field(tickableCls, "TICKING_CATEGORIES").get(null);
        if (tickingObj instanceof Collection<?> ticking && !ticking.isEmpty()) {
            ticking.removeAll(categories);
        }
    }
}
