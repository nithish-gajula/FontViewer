package com.nithishgajula.fontviewer

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.documentfile.provider.DocumentFile
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.io.File
import java.io.FileOutputStream
import androidx.core.content.edit

class CustomFontViewer : AppCompatActivity() {

    companion object {
        private const val PREFS_NAME = "font_viewer_prefs"
        private const val KEY_TREE_URI = "key_tree_uri"
        private const val INTENT_FLAGS_FOR_URI = (Intent.FLAG_GRANT_READ_URI_PERMISSION
                or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    }

    private lateinit var pathTextInputLayout: TextInputLayout
    private lateinit var contentEditText: TextInputEditText
    private lateinit var pathButton: FloatingActionButton
    private lateinit var pathEditText: EditText
    private lateinit var showButton: FloatingActionButton
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: CustomFontAdapter

    // Keep the picked tree URI (persisted permission)
    private var pickedTreeUri: Uri? = null

    // Directory picker launcher
    private val pickDirectoryLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                // Persist permission
                try {
                    contentResolver.takePersistableUriPermission(uri, INTENT_FLAGS_FOR_URI)
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                // save to prefs and update UI
                persistPickedTreeUri(uri)
                pickedTreeUri = uri
                pathEditText.setText("/storage/emulated/0/" + readableTreePath(uri))
//                pathEditText.text = readableTreePath(uri)
                Toast.makeText(this, "Folder selected", Toast.LENGTH_SHORT).show()



            } else {
                Toast.makeText(this, "No folder selected", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_custom_font_viewer)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        pathTextInputLayout = findViewById(R.id.path_til)
        pathButton = findViewById(R.id.choose_path_btn_id)
        contentEditText = findViewById(R.id.content_id)
        pathEditText = findViewById(R.id.path_tv_id)
        showButton = findViewById(R.id.show_fonts_btn_id)
        recyclerView = findViewById(R.id.default_fonts_container_id)

        supportActionBar?.apply {
            title = "Custom Font Viewer" // Optional title
        }



        // RecyclerView setup
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = CustomFontAdapter(this, listOf(), "")
        recyclerView.adapter = adapter

        // Restore previously picked tree URI (if any)
        restorePickedTreeUriIfAvailable()

        pathButton.setOnClickListener {
            // launch directory picker
            pickDirectoryLauncher.launch(null)
        }

        pathTextInputLayout.setEndIconOnClickListener {
            pickDirectoryLauncher.launch(null)
        }

        showButton.setOnClickListener {
            val text = contentEditText.text?.toString() ?: ""
            if (pickedTreeUri == null) {
                Toast.makeText(this, "Please choose a folder first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val fonts = scanFontFilesInTree(pickedTreeUri!!)
            if (fonts.isEmpty()) {
                Toast.makeText(this, "No .ttf or .otf files found in chosen folder", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Copy fonts into app cache and load typefaces
            val fontItems = mutableListOf<FontItem>()
            val cacheFontsDir = File(cacheDir, "fonts")
            if (!cacheFontsDir.exists()) cacheFontsDir.mkdirs()

            for (doc in fonts) {
                val name = doc.name ?: continue
                val destFile = File(cacheFontsDir, name)
                copyDocumentToFile(doc.uri, destFile)
                val tf = try {
                    Typeface.createFromFile(destFile)
                } catch (ex: Exception) {
                    null
                }
                if (tf != null) {
                    fontItems.add(FontItem(name, destFile.absolutePath, tf))
                }
            }

            adapter.setFonts(fontItems)
            adapter.setText(if (text.isBlank()) "Sample Text" else text)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.toolbar_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_option1 -> {
                val intent = Intent(this, FontViewer::class.java)
                startActivity(intent)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // --- Persistence helpers ---

    private fun persistPickedTreeUri(uri: Uri) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_TREE_URI, uri.toString()) }
    }

    private fun clearPersistedTreeUri() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_TREE_URI).apply()
        pickedTreeUri = null
//        pathEditText.text = ""
        pathEditText.setText("")
    }

    private fun restorePickedTreeUriIfAvailable() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val uriString = prefs.getString(KEY_TREE_URI, null) ?: return

        val uri = try {
            Uri.parse(uriString)
        } catch (e: Exception) {
            null
        }
        if (uri == null) {
            clearPersistedTreeUri()
            return
        }

        // Check if we still have persisted permission for this URI
        val hasPermission = contentResolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }

        if (!hasPermission) {
            // Permission revoked — clear saved entry and prompt user to re-pick
            clearPersistedTreeUri()
            Toast.makeText(this, "Saved folder permission was revoked. Please pick folder again.", Toast.LENGTH_LONG).show()
            return
        }

        // Good — we can use it
        pickedTreeUri = uri
        pathEditText.setText("/storage/emulated/0/" + readableTreePath(uri))
//        pathEditText.text = readableTreePath(uri)
    }

    // --- Utility functions (same as earlier) ---

    private fun readableTreePath(uri: Uri): String {
        val last = uri.lastPathSegment ?: return uri.toString()
        return if (last.contains(":")) last.substringAfter(":") else last
    }

    private fun scanFontFilesInTree(treeUri: Uri): List<DocumentFile> {
        val result = mutableListOf<DocumentFile>()
        val docFile = DocumentFile.fromTreeUri(this, treeUri) ?: return result

        for (child in docFile.listFiles()) {
            if (child.isDirectory) {
                for (sub in child.listFiles()) {
                    if (isFontFile(sub)) result.add(sub)
                }
            } else {
                if (isFontFile(child)) result.add(child)
            }
        }
        return result
    }

    private fun isFontFile(f: DocumentFile): Boolean {
        val name = f.name?.lowercase() ?: return false
        return name.endsWith(".ttf") || name.endsWith(".otf")
    }

    private fun copyDocumentToFile(uri: Uri, dest: File) {
        try {
            contentResolver.openInputStream(uri).use { input ->
                if (input == null) return
                FileOutputStream(dest).use { out ->
                    input.copyTo(out)
                }
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }
}

