package dev.nasuta.stm.lab1

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Task 1: add DrawView to the window layout
        setContentView(R.layout.activity_main)
        val layout = findViewById<ConstraintLayout>(R.id.mainView)
        val drawView = DrawView(this)
        layout.addView(drawView)
    }
}
