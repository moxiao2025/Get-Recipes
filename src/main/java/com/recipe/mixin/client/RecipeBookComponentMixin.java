package com.recipe.mixin.client;

import com.recipe.client.LocalRecipeUnlocker;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 在未安装本 mod 的服务器上，点击本地配方时服务端会忽略占位请求（静默），
 * 因此在客户端向服务端发送请求之后，于客户端本地直接展示幽灵配方（材料摆放提示），
 * 行为与服务端在材料不足时回传 ClientboundPlaceGhostRecipePacket 一致。
 * 服务器已安装本 mod 时，所有条目都由服务端下发（低位 ID），不会触发这里。
 *
 * 注：注入 tryPlaceRecipe 内部对 handlePlaceRecipe 的调用点（这样只有"真正发包"的
 * 分支才会补齐幽灵配方，语义与原版一致），并同时提供两种回调签名：
 *   26.1 - 26.3：tryPlaceRecipe 返回 boolean，必须用 CallbackInfoReturnable；
 *   26.4 起     ：tryPlaceRecipe 返回 void，必须用 CallbackInfo。
 * 两种情况都用精确描述符 + require = 0 声明，在当前版本不存在的那一个会被静默跳过。
 * 注意：require = 0 只容忍"方法不存在"，不能容忍"回调类型不符"，因此必须区分描述符。
 */
@Mixin(RecipeBookComponent.class)
public abstract class RecipeBookComponentMixin {

	private static final String TRY_PLACE_RECIPE = "(Lnet/minecraft/client/gui/screens/recipebook/RecipeCollection;Lnet/minecraft/world/item/crafting/display/RecipeDisplayId;Z)";
	private static final String HANDLE_PLACE_RECIPE = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;handlePlaceRecipe(ILnet/minecraft/world/item/crafting/display/RecipeDisplayId;Z)V";

	@Inject(
		method = "tryPlaceRecipe" + TRY_PLACE_RECIPE + "Z",
		at = @At(value = "INVOKE", target = HANDLE_PLACE_RECIPE, shift = At.Shift.AFTER),
		require = 0
	)
	private void getrecipes$showGhostRecipeForLocalEntry(
		final RecipeCollection collection, final RecipeDisplayId recipe, final boolean useMaxItems,
		final CallbackInfoReturnable<Boolean> cir
	) {
		getrecipes$showGhostRecipe(recipe);
	}

	@Inject(
		method = "tryPlaceRecipe" + TRY_PLACE_RECIPE + "V",
		at = @At(value = "INVOKE", target = HANDLE_PLACE_RECIPE, shift = At.Shift.AFTER),
		require = 0
	)
	private void getrecipes$showGhostRecipeForLocalEntryVoid(
		final RecipeCollection collection, final RecipeDisplayId recipe, final boolean useMaxItems,
		final CallbackInfo ci
	) {
		getrecipes$showGhostRecipe(recipe);
	}

	private void getrecipes$showGhostRecipe(final RecipeDisplayId recipe) {
		if (!LocalRecipeUnlocker.isActive()) {
			return;
		}
		RecipeDisplayEntry entry = LocalRecipeUnlocker.getEntry(recipe);
		if (entry != null) {
			((RecipeBookComponent) (Object) this).fillGhostRecipe(entry.display());
		}
	}
}
