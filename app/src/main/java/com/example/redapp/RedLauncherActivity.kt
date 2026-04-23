package com.example.redapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class RedLauncherActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            // Standard, idiomatic way to launch an internal activity
            val intent = Intent(this, RedDisplayActivity::class.java)
            startActivity(intent)
        } catch (e: Exception) {
            // Generic error message that doesn't reference other apps
            Toast.makeText(this, "Red App error: ${e.message}", Toast.LENGTH_LONG).show()
        }
        
        finish() // Close the launcher immediately
    }
}
