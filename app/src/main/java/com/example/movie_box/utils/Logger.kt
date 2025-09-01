package com.example.movie_box.utils

import android.util.Log

/**
 * Centralized logging utility with different log levels and conditional logging
 */
object Logger {
    private const val TAG = "SidhuBox"
    
    fun d(message: String, tag: String = TAG) {
        Log.d(tag, message)
    }
    
    fun i(message: String, tag: String = TAG) {
        Log.i(tag, message)
    }
    
    fun w(message: String, throwable: Throwable? = null, tag: String = TAG) {
        Log.w(tag, message, throwable)
    }
    
    fun e(message: String, throwable: Throwable? = null, tag: String = TAG) {
        Log.e(tag, message, throwable)
    }
    
    fun api(message: String) {
        d(message, "${TAG}_API")
    }
    
    fun ui(message: String) {
        d(message, "${TAG}_UI")
    }
    
    fun player(message: String) {
        d(message, "${TAG}_PLAYER")
    }
}
