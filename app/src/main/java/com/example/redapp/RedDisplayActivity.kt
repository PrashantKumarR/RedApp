package com.example.redapp

import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.util.Log
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class RedDisplayActivity : AppCompatActivity() {

    var detector: AccessibilityThreatDetector? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_red_display)

        val textView = findViewById<TextView>(R.id.textView)
        textView.movementMethod = ScrollingMovementMethod()

        detector = AccessibilityThreatDetector(this)
        displayDangerousApps(textView)

        detector?.registerAccessibilityStateListener { displayDangerousApps(textView) }
    }

    private fun displayDangerousApps(textView: TextView) {

        // 1. Detect Enabled Accessibility Services
        val threatReport: List<ServiceThreat> = detector?.scan() ?: emptyList()

        // Display results
        if (threatReport.isEmpty()) {
            textView.text = "No potentially dangerous apps detected."
        } else {
            val sb = StringBuilder("Potential Attackers Detected:\n\n")
            threatReport.forEach { sb.append("• ${it.packageName}, ${it.serviceName}, watches app switch: ${it.watchesAppSwitch}\n") }
            textView.text = sb.toString()
            Log.d("AccessibilityThreat", "Dangerous apps detected: ${threatReport.joinToString(",\n")}")
        }
    }
}
