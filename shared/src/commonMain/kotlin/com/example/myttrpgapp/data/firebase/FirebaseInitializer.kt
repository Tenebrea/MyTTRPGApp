package com.example.myttrpgapp.data.firebase

/**
 * Initializes Firebase for the current platform. Must run before any Firebase call,
 * which means before the first composition that touches [com.example.myttrpgapp.di.AppGraph].
 */
expect fun initFirebase()
