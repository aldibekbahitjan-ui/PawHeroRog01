package com.example.activitypet.engine

import kotlinx.serialization.Serializable

@Serializable
enum class PawAvatarBodyType { PETITE, BALANCED, STRONG }

@Serializable
enum class PawAvatarSkinTone { FAIR, WARM, TAN, DEEP }

@Serializable
enum class PawAvatarHairStyle { BOB, SHORT, WAVY, PONYTAIL }

@Serializable
enum class PawAvatarHairColor { BLACK, BROWN, BLONDE, RED }

@Serializable
enum class PawAvatarEyeStyle { ROUND, SOFT, SHARP }

@Serializable
enum class PawAvatarOutfitStyle { SPORT, CASUAL, FARMER, MAGE }

@Serializable
enum class PawAvatarPalette { MINT, ROSE, SKY, AMBER, LILAC }

@Serializable
enum class PawAvatarAccessory { NONE, BANDANA, GLASSES, PENDANT, SATCHEL }

@Serializable
data class PawAvatar(
    val bodyType: PawAvatarBodyType = PawAvatarBodyType.BALANCED,
    val skinTone: PawAvatarSkinTone = PawAvatarSkinTone.WARM,
    val hairStyle: PawAvatarHairStyle = PawAvatarHairStyle.BOB,
    val hairColor: PawAvatarHairColor = PawAvatarHairColor.BROWN,
    val eyeStyle: PawAvatarEyeStyle = PawAvatarEyeStyle.SOFT,
    val outfitStyle: PawAvatarOutfitStyle = PawAvatarOutfitStyle.SPORT,
    val palette: PawAvatarPalette = PawAvatarPalette.LILAC,
    val accessory: PawAvatarAccessory = PawAvatarAccessory.BANDANA,
)
