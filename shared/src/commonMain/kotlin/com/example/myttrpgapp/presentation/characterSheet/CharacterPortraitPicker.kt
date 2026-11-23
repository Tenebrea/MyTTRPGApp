package com.example.myttrpgapp.presentation.characterSheet

/** Bytes chosen in the platform image picker. */
class PickedImage(val bytes: ByteArray)

/** Opens the platform image picker; returns null when the user cancels. */
expect suspend fun pickCharacterPortrait(): PickedImage?
