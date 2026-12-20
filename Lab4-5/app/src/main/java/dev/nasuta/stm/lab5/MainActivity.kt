package dev.nasuta.stm.lab5

import android.Manifest.permission.ACCESS_LOCAL_NETWORK
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputLayout
import dev.nasuta.stm.mapservice.MapGeometry
import dev.nasuta.stm.mapservice.MapImage
import io.grpc.Status
import io.grpc.StatusException
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private var client: MapClient? = null
    private var geometry: MapGeometry? = null
    private var attribution = ""
    private var fillingFields = false

    private lateinit var scrollView: ScrollView
    private lateinit var serverEdit: EditText
    private lateinit var connectButton: Button
    private lateinit var statusText: TextView
    private lateinit var overviewMap: OverviewMapView
    private lateinit var coordinateType: RadioGroup
    private lateinit var leftEdit: EditText
    private lateinit var topEdit: EditText
    private lateinit var rightEdit: EditText
    private lateinit var bottomEdit: EditText
    private lateinit var getMapButton: Button
    private lateinit var resultImage: ImageView

    // Android 17 asks the user for access to the local network
    private val localNetworkPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) connect() else setStatus("Local network permission denied")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        scrollView = findViewById(R.id.mainView)
        serverEdit = findViewById(R.id.serverEdit)
        connectButton = findViewById(R.id.connectButton)
        statusText = findViewById(R.id.statusText)
        overviewMap = findViewById(R.id.overviewMap)
        coordinateType = findViewById(R.id.coordinateType)
        leftEdit = findViewById(R.id.leftEdit)
        topEdit = findViewById(R.id.topEdit)
        rightEdit = findViewById(R.id.rightEdit)
        bottomEdit = findViewById(R.id.bottomEdit)
        getMapButton = findViewById(R.id.getMapButton)
        resultImage = findViewById(R.id.resultImage)

        connectButton.setOnClickListener { connectWithPermission() }
        getMapButton.setOnClickListener { getMap() }

        // Lab 5, task 2: rectangle drawn on the map -> text fields
        overviewMap.onSelectionDrawn = { fillFields(it) }

        // Lab 5, task 2: text fields -> rectangle on the map
        for (edit in listOf(leftEdit, topEdit, rightEdit, bottomEdit)) {
            edit.doAfterTextChanged {
                if (!fillingFields) overviewMap.selection = readSelection()
            }
        }

        coordinateType.setOnCheckedChangeListener { _, _ ->
            updateHints()
            overviewMap.selection?.let { fillFields(it) }
        }
        updateHints()
    }

    override fun onDestroy() {
        super.onDestroy()
        client?.close()
    }

    private fun connectWithPermission() {
        if (Build.VERSION.SDK_INT >= 37 &&
            checkSelfPermission(ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
        ) {
            localNetworkPermissionRequest.launch(ACCESS_LOCAL_NETWORK)
        } else {
            connect()
        }
    }

    // Downloads the map description and the whole map, shown scaled down as the overview
    private fun connect() = runRequest("Connecting...") {
        client?.close()
        client = null
        geometry = null
        overviewMap.map = null

        val newClient = MapClient(serverEdit.text.toString().trim())
        client = newClient
        val info = newClient.getInfo()
        val map = decode(newClient.getByPixels(0, 0, info.width - 1, info.height - 1))

        geometry = MapGeometry(info.width, info.height, info.originX, info.originY, info.pixelSize)
        attribution = info.attribution
        overviewMap.map = map
        // Start with the middle of the map selected
        val area = Rect(info.width / 4, info.height / 4, info.width * 3 / 4, info.height * 3 / 4)
        overviewMap.selection = area
        fillFields(area)
        "Connected: ${info.name}, ${info.width} x ${info.height} px\n${info.attribution}"
    }

    // Lab 5, task 1: send the values from the text fields in the selected coordinate type
    private fun getMap() = runRequest("Downloading...") {
        val client = client ?: throw IllegalArgumentException("Connect to the server first")
        val image = when (coordinateType.checkedRadioButtonId) {
            R.id.pixelsRadio ->
                client.getByPixels(int(leftEdit), int(topEdit), int(rightEdit), int(bottomEdit))

            R.id.metersRadio ->
                client.getByMeters(double(leftEdit), double(topEdit), double(rightEdit), double(bottomEdit))

            else ->
                client.getByLatLon(double(leftEdit), double(topEdit), double(rightEdit), double(bottomEdit))
        }

        // Lab 5, task 3: draw the image returned by the service
        val bitmap = decode(image)
        resultImage.setImageBitmap(bitmap)
        scrollView.post { scrollView.smoothScrollTo(0, resultImage.top) }
        "Received ${bitmap.width} x ${bitmap.height} px\n$attribution"
    }

    // Lab 5, task 4: requests run outside the UI thread and every error is shown to the user
    private fun runRequest(message: String, request: suspend () -> String) {
        setStatus(message)
        connectButton.isEnabled = false
        getMapButton.isEnabled = false
        lifecycleScope.launch {
            try {
                setStatus(request())
            } catch (e: StatusException) {
                setStatus(
                    when (e.status.code) {
                        Status.Code.UNAVAILABLE, Status.Code.DEADLINE_EXCEEDED ->
                            "Error: the server is not available"

                        else -> "Error: ${e.status.description ?: e.status.code}"
                    }
                )
            } catch (e: IllegalArgumentException) {
                setStatus("Error: ${e.message}")
            } finally {
                connectButton.isEnabled = true
                getMapButton.isEnabled = geometry != null
            }
        }
    }

    private fun decode(image: MapImage): Bitmap {
        val bytes = image.png.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalArgumentException("The server returned a wrong image")
    }

    private fun int(edit: EditText): Int =
        edit.text.toString().toIntOrNull()
            ?: throw IllegalArgumentException("Enter four whole numbers")

    private fun double(edit: EditText): Double =
        edit.text.toString().toDoubleOrNull()
            ?: throw IllegalArgumentException("Enter four numbers")

    // Converts the text fields to map pixels; null if the values are not a valid area
    private fun readSelection(): Rect? {
        val geometry = geometry ?: return null
        return try {
            val area = when (coordinateType.checkedRadioButtonId) {
                R.id.pixelsRadio ->
                    Rect(int(leftEdit), int(topEdit), int(rightEdit), int(bottomEdit))

                R.id.metersRadio -> Rect(
                    geometry.xToPixel(double(leftEdit)), geometry.yToPixel(double(topEdit)),
                    geometry.xToPixel(double(rightEdit)), geometry.yToPixel(double(bottomEdit)),
                )

                else -> Rect(
                    geometry.lonToPixel(double(leftEdit)), geometry.latToPixel(double(topEdit)),
                    geometry.lonToPixel(double(rightEdit)), geometry.latToPixel(double(bottomEdit)),
                )
            }
            geometry.requireValidArea(area.left, area.top, area.right, area.bottom)
            area
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    // Writes the area to the text fields in the selected coordinate type
    private fun fillFields(area: Rect) {
        val geometry = geometry ?: return
        fillingFields = true
        when (coordinateType.checkedRadioButtonId) {
            R.id.pixelsRadio -> {
                leftEdit.setText(area.left.toString())
                topEdit.setText(area.top.toString())
                rightEdit.setText(area.right.toString())
                bottomEdit.setText(area.bottom.toString())
            }

            R.id.metersRadio -> {
                leftEdit.setText(format(geometry.pixelToX(area.left), 2))
                topEdit.setText(format(geometry.pixelToY(area.top), 2))
                rightEdit.setText(format(geometry.pixelToX(area.right), 2))
                bottomEdit.setText(format(geometry.pixelToY(area.bottom), 2))
            }

            else -> {
                leftEdit.setText(format(geometry.pixelToLon(area.left), 6))
                topEdit.setText(format(geometry.pixelToLat(area.top), 6))
                rightEdit.setText(format(geometry.pixelToLon(area.right), 6))
                bottomEdit.setText(format(geometry.pixelToLat(area.bottom), 6))
            }
        }
        fillingFields = false
    }

    private fun format(value: Double, decimals: Int): String =
        String.format(Locale.US, "%.${decimals}f", value)

    private fun updateHints() {
        val (x, y) = when (coordinateType.checkedRadioButtonId) {
            R.id.pixelsRadio -> "X [px]" to "Y [px]"
            R.id.metersRadio -> "X [m]" to "Y [m]"
            else -> "Longitude [°]" to "Latitude [°]"
        }
        findViewById<TextInputLayout>(R.id.leftLayout).hint = x
        findViewById<TextInputLayout>(R.id.topLayout).hint = y
        findViewById<TextInputLayout>(R.id.rightLayout).hint = x
        findViewById<TextInputLayout>(R.id.bottomLayout).hint = y
    }

    private fun setStatus(status: String) {
        statusText.text = status
    }
}
