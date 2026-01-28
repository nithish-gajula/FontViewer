package com.nithishgajula.fontviewer

import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText

class FontViewer : AppCompatActivity() {

    private lateinit var editText: TextInputEditText
    private lateinit var showButton: FloatingActionButton
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: FontAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_font_viewer)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        editText = findViewById(R.id.content_id)
        showButton = findViewById(R.id.show_fonts_btn_id)
        recyclerView = findViewById(R.id.default_fonts_container_id)

        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true) // Optional back button
            title = "Default Font Viewer" // Optional title
        }


        // RecyclerView setup
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = FontAdapter(this, listOf(), "")
        recyclerView.adapter = adapter

        // On click collect fonts and update adapter
        showButton.setOnClickListener {
            val text = editText.text?.toString() ?: ""
            val fonts = collectFontResourceIds()
            if (fonts.isEmpty()) {
                Toast.makeText(this, "No fonts found in res/font", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            adapter.setFonts(fonts)
            adapter.setText(text)
        }


    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun collectFontResourceIds(): List<Int> {
        val fonts = mutableListOf<Int>()
        try {
            val fields = R.font::class.java.fields
            for (f in fields) {
                try {
                    val id = f.getInt(null)
                    val name = f.name
                    fonts.add(id)
                } catch (_: Exception) {
                    // ignore non-int fields
                }
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }

        // Optionally: sort by name (stable ordering)
        return fonts.sortedBy { resources.getResourceEntryName(it) }
    }
}

