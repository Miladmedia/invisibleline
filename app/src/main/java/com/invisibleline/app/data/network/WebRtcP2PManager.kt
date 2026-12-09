package com.invisibleline.app.data.network

import android.content.Context
import com.invisibleline.app.domain.crypto.E2EECryptoManager
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import java.nio.ByteBuffer

/**
 * تونل مستقیم WebRTC DataChannel با استفاده از سرورهای رایگان Google STUN
 * برای انتقال مستقیم دیتا (عکس‌های WebP و ویس) از رم گوشی اول به رم گوشی دوم.
 */
class WebRtcP2PManager(
    private val context: Context,
    private val signalingClient: MqttSignalingClient,
    private val cryptoManager: E2EECryptoManager
) {
    private var peerConnectionFactory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var dataChannel: DataChannel? = null

    private val iceServers = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()
    )

    fun initialize() {
        if (peerConnectionFactory != null) return
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(context).createInitializationOptions()
        )
        peerConnectionFactory = PeerConnectionFactory.builder().createPeerConnectionFactory()
    }

    fun openDirectChannel(onBytesReceived: (ByteArray) -> Unit) {
        initialize()
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers)
        peerConnection = peerConnectionFactory?.createPeerConnection(
            rtcConfig,
            object : PeerConnection.Observer {
                override fun onIceCandidate(candidate: IceCandidate?) {
                    candidate?.let {
                        signalingClient.sendWebRtcSignal("ICE|${it.sdpMid}|${it.sdpMLineIndex}|${it.sdp}")
                    }
                }

                override fun onDataChannel(channel: DataChannel?) {
                    dataChannel = channel
                    registerDataChannelObserver(channel, onBytesReceived)
                }

                override fun onSignalingChange(p0: PeerConnection.SignalingState?) {}
                override fun onIceConnectionChange(p0: PeerConnection.IceConnectionState?) {}
                override fun onIceConnectionReceivingChange(p0: Boolean) {}
                override fun onIceGatheringChange(p0: PeerConnection.IceGatheringState?) {}
                override fun onIceCandidatesRemoved(p0: Array<out IceCandidate>?) {}
                override fun onAddStream(p0: org.webrtc.MediaStream?) {}
                override fun onRemoveStream(p0: org.webrtc.MediaStream?) {}
                override fun onRenegotiationNeeded() {}
            }
        )

        val init = DataChannel.Init().apply { ordered = true }
        dataChannel = peerConnection?.createDataChannel("invisible_line_p2p", init)
        registerDataChannelObserver(dataChannel, onBytesReceived)

        peerConnection?.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                desc?.let {
                    peerConnection?.setLocalDescription(SimpleSdpObserver(), it)
                    signalingClient.sendWebRtcSignal("OFFER|${it.description}")
                }
            }
        }, MediaConstraints())
    }

    fun sendEncryptedBytes(bytes: ByteArray, sharedSecret: String): Boolean {
        val channel = dataChannel ?: return false
        if (channel.state() != DataChannel.State.OPEN) return false
        val encrypted = cryptoManager.encrypt(bytes, sharedSecret)
        return channel.send(DataChannel.Buffer(ByteBuffer.wrap(encrypted), true))
    }

    private fun registerDataChannelObserver(
        channel: DataChannel?,
        onBytesReceived: (ByteArray) -> Unit
    ) {
        channel?.registerObserver(object : DataChannel.Observer {
            override fun onBufferedAmountChange(previousAmount: Long) {}
            override fun onStateChange() {}
            override fun onMessage(buffer: DataChannel.Buffer?) {
                val data = buffer?.data ?: return
                val bytes = ByteArray(data.remaining())
                data.get(bytes)
                onBytesReceived(bytes)
            }
        })
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(p0: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(p0: String?) {}
        override fun onSetFailure(p0: String?) {}
    }
}
