package com.example.data.model

import androidx.annotation.StringRes
import com.example.R

data class UseTypeVocabulary(
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int,
    @StringRes val itemSingularRes: Int,
    @StringRes val itemsPluralRes: Int,
    @StringRes val addItemRes: Int,
    @StringRes val workspaceLabelRes: Int,
    @StringRes val defaultWorkspaceRes: Int,
    @StringRes val supplierLabelRes: Int,
    @StringRes val locationLabelRes: Int,
    @StringRes val managerRoleRes: Int,
    @StringRes val staffRoleRes: Int,
    @StringRes val categoryChipsRes: List<Int>,
    @StringRes val locationChipsRes: List<Int>,
)

object UseTypeVocabularies {
    fun forType(useType: UseType): UseTypeVocabulary = when (useType) {
        UseType.SHOP -> UseTypeVocabulary(
            labelRes = R.string.use_type_shop_title,
            descriptionRes = R.string.use_type_shop_desc,
            itemSingularRes = R.string.vocab_shop_item,
            itemsPluralRes = R.string.vocab_shop_items,
            addItemRes = R.string.vocab_shop_add_item,
            workspaceLabelRes = R.string.vocab_shop_workspace,
            defaultWorkspaceRes = R.string.vocab_shop_default_name,
            supplierLabelRes = R.string.vocab_shop_supplier,
            locationLabelRes = R.string.vocab_shop_location,
            managerRoleRes = R.string.vocab_shop_manager,
            staffRoleRes = R.string.vocab_shop_staff,
            categoryChipsRes = listOf(
                R.string.cat_shop_dairy,
                R.string.cat_shop_snacks,
                R.string.cat_shop_drinks,
                R.string.cat_shop_groceries,
                R.string.cat_shop_personal,
            ),
            locationChipsRes = listOf(
                R.string.loc_shop_shelf,
                R.string.loc_shop_chiller,
                R.string.loc_shop_backroom,
            ),
        )

        UseType.PHARMACY -> UseTypeVocabulary(
            labelRes = R.string.use_type_pharmacy_title,
            descriptionRes = R.string.use_type_pharmacy_desc,
            itemSingularRes = R.string.vocab_pharmacy_item,
            itemsPluralRes = R.string.vocab_pharmacy_items,
            addItemRes = R.string.vocab_pharmacy_add_item,
            workspaceLabelRes = R.string.vocab_pharmacy_workspace,
            defaultWorkspaceRes = R.string.vocab_pharmacy_default_name,
            supplierLabelRes = R.string.vocab_pharmacy_supplier,
            locationLabelRes = R.string.vocab_pharmacy_location,
            managerRoleRes = R.string.vocab_pharmacy_manager,
            staffRoleRes = R.string.vocab_pharmacy_staff,
            categoryChipsRes = listOf(
                R.string.cat_pharm_tablets,
                R.string.cat_pharm_syrups,
                R.string.cat_pharm_first_aid,
                R.string.cat_pharm_baby,
                R.string.cat_pharm_vitamins,
            ),
            locationChipsRes = listOf(
                R.string.loc_pharm_rack,
                R.string.loc_pharm_fridge,
                R.string.loc_pharm_counter,
            ),
        )

        UseType.RESTAURANT -> UseTypeVocabulary(
            labelRes = R.string.use_type_restaurant_title,
            descriptionRes = R.string.use_type_restaurant_desc,
            itemSingularRes = R.string.vocab_restaurant_item,
            itemsPluralRes = R.string.vocab_restaurant_items,
            addItemRes = R.string.vocab_restaurant_add_item,
            workspaceLabelRes = R.string.vocab_restaurant_workspace,
            defaultWorkspaceRes = R.string.vocab_restaurant_default_name,
            supplierLabelRes = R.string.vocab_restaurant_supplier,
            locationLabelRes = R.string.vocab_restaurant_location,
            managerRoleRes = R.string.vocab_restaurant_manager,
            staffRoleRes = R.string.vocab_restaurant_staff,
            categoryChipsRes = listOf(
                R.string.cat_rest_produce,
                R.string.cat_rest_dairy,
                R.string.cat_rest_sauces,
                R.string.cat_rest_spices,
                R.string.cat_rest_frozen,
            ),
            locationChipsRes = listOf(
                R.string.loc_rest_fridge,
                R.string.loc_rest_freezer,
                R.string.loc_rest_dry_store,
            ),
        )

        UseType.HOME -> UseTypeVocabulary(
            labelRes = R.string.use_type_home_title,
            descriptionRes = R.string.use_type_home_desc,
            itemSingularRes = R.string.vocab_home_item,
            itemsPluralRes = R.string.vocab_home_items,
            addItemRes = R.string.vocab_home_add_item,
            workspaceLabelRes = R.string.vocab_home_workspace,
            defaultWorkspaceRes = R.string.vocab_home_default_name,
            supplierLabelRes = R.string.vocab_home_supplier,
            locationLabelRes = R.string.vocab_home_location,
            managerRoleRes = R.string.vocab_home_member,
            staffRoleRes = R.string.vocab_home_member,
            categoryChipsRes = listOf(
                R.string.cat_home_fridge,
                R.string.cat_home_pantry,
                R.string.cat_home_frozen,
                R.string.cat_home_medicine,
                R.string.cat_home_snacks,
            ),
            locationChipsRes = listOf(
                R.string.loc_home_fridge,
                R.string.loc_home_cupboard,
                R.string.loc_home_freezer,
            ),
        )
    }
}
