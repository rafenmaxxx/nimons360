package com.nimons360.ui.home

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.nimons360.R

class HomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate: started")
        setContentView(R.layout.home_activity)
        Log.d(TAG, "layout inflated")
    }

    companion object {
        private const val TAG = "HomeActivityDebug"
    }
}
