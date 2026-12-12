package dev.nasuta.stm.lab3

import android.Manifest.permission.BLUETOOTH_CONNECT
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.VibrationEffect
import android.os.VibratorManager
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.material.materialswitch.MaterialSwitch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@SuppressLint("MissingPermission")
class MainActivity : AppCompatActivity(), ChatListener {
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var pairedDevices: Set<BluetoothDevice> = emptySet()
    private var targetDevice: BluetoothDevice? = null

    private var server: Server? = null
    private var client: Client? = null
    private var connection: Connection? = null
    private var remoteName = "Them"

    private lateinit var pairedDevicesSpinner: Spinner
    private lateinit var serverButton: Button
    private lateinit var clientButton: Button
    private lateinit var disconnectButton: Button
    private lateinit var statusText: TextView
    private lateinit var notifySwitch: MaterialSwitch
    private lateinit var messageEdit: EditText
    private lateinit var sendButton: Button

    private val history = ArrayList<String>()
    private lateinit var historyAdapter: ArrayAdapter<String>
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    private var toneGenerator: ToneGenerator? = null

    // Task 1: launcher checking the BLUETOOTH_CONNECT permission
    private val bluetoothPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            when {
                permissions.getOrDefault(BLUETOOTH_CONNECT, false) -> enableBluetooth()
                else -> setStatus("Bluetooth permission denied")
            }
        }

    // Task 1: launcher checking whether Bluetooth was turned on
    private val requestEnableBluetooth =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                onBluetoothReady()
            } else {
                setStatus("Bluetooth is off")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        pairedDevicesSpinner = findViewById(R.id.pairedDevicesSpinner)
        serverButton = findViewById(R.id.serverButton)
        clientButton = findViewById(R.id.clientButton)
        disconnectButton = findViewById(R.id.disconnectButton)
        statusText = findViewById(R.id.statusText)
        notifySwitch = findViewById(R.id.notifySwitch)
        messageEdit = findViewById(R.id.messageEdit)
        sendButton = findViewById(R.id.sendButton)

        historyAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, history)
        findViewById<ListView>(R.id.historyList).adapter = historyAdapter

        serverButton.setOnClickListener { startServer() }
        clientButton.setOnClickListener { startClient() }
        disconnectButton.setOnClickListener { disconnect("Disconnected") }
        sendButton.setOnClickListener { sendMessage() }
        messageEdit.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage()
                true
            } else {
                false
            }
        }

        toneGenerator = try {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
        } catch (_: RuntimeException) {
            null
        }

        setConnectButtonsEnabled(false)

        // Task 1: ask for the permission, then turn Bluetooth on
        // Change: BluetoothManager instead of the deprecated BluetoothAdapter.getDefaultAdapter()
        bluetoothAdapter = getSystemService(BluetoothManager::class.java)?.adapter
        if (bluetoothAdapter == null) {
            setStatus("This device does not support Bluetooth")
        } else if (ActivityCompat.checkSelfPermission(this, BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            bluetoothPermissionRequest.launch(arrayOf(BLUETOOTH_CONNECT))
        } else {
            enableBluetooth()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        closeAll()
        toneGenerator?.release()
    }

    // Task 1: ask the user to turn Bluetooth on if it is off
    private fun enableBluetooth() {
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) {
            val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            requestEnableBluetooth.launch(enableBtIntent)
        } else {
            onBluetoothReady()
        }
    }

    private fun onBluetoothReady() {
        setStatus("Not connected")
        loadPairedDevices()
        setConnectButtonsEnabled(true)
    }

    // Task 2: fill the drop-down list with paired devices
    private fun loadPairedDevices() {
        pairedDevices = bluetoothAdapter!!.bondedDevices
        val pairedDeviceList = ArrayList<String>()
        for (device in pairedDevices) {
            pairedDeviceList.add("${device.name} [${device.address}]")
        }

        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, pairedDeviceList)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        pairedDevicesSpinner.adapter = adapter

        pairedDevicesSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                val deviceDesc = parent.getItemAtPosition(position).toString()
                val mac = deviceDesc.substring(deviceDesc.lastIndexOf('[') + 1, deviceDesc.lastIndexOf(']'))
                targetDevice = pairedDevices.firstOrNull { it.address == mac }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                targetDevice = null
            }
        }
        if (pairedDeviceList.isNotEmpty()) {
            pairedDevicesSpinner.setSelection(0)
        } else {
            setStatus("No paired devices - pair them in system settings")
        }
    }

    // Task 4: this device acts as the server
    private fun startServer() {
        val adapter = bluetoothAdapter ?: return
        closeAll()
        server = Server(adapter, this).also { it.start() }
        setConnectButtonsEnabled(false)
        disconnectButton.isEnabled = true
        setStatus("Waiting for a client...")
    }

    // Task 4: this device acts as the client
    private fun startClient() {
        val device = targetDevice
        if (device == null) {
            Toast.makeText(this, "Select a paired device", Toast.LENGTH_SHORT).show()
            return
        }
        closeAll()
        client = Client(device, this).also { it.start() }
        setConnectButtonsEnabled(false)
        disconnectButton.isEnabled = true
        setStatus("Connecting to ${device.name}...")
    }

    // Task 5: send the text from EditText and add it to the history
    private fun sendMessage() {
        val text = messageEdit.text.toString().replace('\n', ' ').trim()
        val connection = connection ?: return
        if (text.isEmpty()) return
        connection.send(text)
        addToHistory("Me", text)
        messageEdit.text.clear()
    }

    // Change: history entries with time and author
    private fun addToHistory(author: String, text: String) {
        history.add("[${timeFormat.format(Date())}] $author: $text")
        historyAdapter.notifyDataSetChanged()
    }

    // Change: "Disconnect" button and handling of a lost connection
    private fun disconnect(status: String) {
        closeAll()
        setConnectButtonsEnabled(bluetoothAdapter?.isEnabled == true)
        disconnectButton.isEnabled = false
        sendButton.isEnabled = false
        setStatus(status)
    }

    private fun closeAll() {
        server?.close()
        server = null
        client?.close()
        client = null
        connection?.close()
        connection = null
    }

    private fun setConnectButtonsEnabled(enabled: Boolean) {
        serverButton.isEnabled = enabled
        clientButton.isEnabled = enabled
        pairedDevicesSpinner.isEnabled = enabled
    }

    private fun setStatus(status: String) {
        statusText.text = "Status: $status"
    }

    // Extra task: short sound and vibration on incoming message
    private fun notifyIncomingMessage() {
        if (!notifySwitch.isChecked) return
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
        getSystemService(VibratorManager::class.java)
            ?.defaultVibrator
            ?.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    // Change: ChatListener callbacks come from background threads, so switch to the UI thread

    override fun onConnected(socket: BluetoothSocket) {
        runOnUiThread {
            server = null
            client = null
            // Task 5: open the input/output streams once the connection is established
            val connection = Connection(socket, this)
            this.connection = connection
            connection.start()
            sendButton.isEnabled = true
            disconnectButton.isEnabled = true
            val name = socket.remoteDevice.name ?: socket.remoteDevice.address
            remoteName = name
            setStatus("Connected to $name")
            history.add("--- Connected to $name ---")
            historyAdapter.notifyDataSetChanged()
        }
    }

    override fun onMessage(message: String) {
        runOnUiThread {
            addToHistory(remoteName, message)
            notifyIncomingMessage()
        }
    }

    override fun onDisconnected() {
        runOnUiThread {
            history.add("--- Connection lost ---")
            historyAdapter.notifyDataSetChanged()
            disconnect("Connection lost")
        }
    }

    override fun onError(message: String) {
        runOnUiThread {
            disconnect(message)
        }
    }
}
