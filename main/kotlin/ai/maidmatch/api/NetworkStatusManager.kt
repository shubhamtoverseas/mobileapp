package ai.maidmatch.api


import ai.maidmatch.utils.reportNonFatal
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ProcessLifecycleOwner

object NetworkStatusManager : DefaultLifecycleObserver {

    private lateinit var connectivityManager: ConnectivityManager
    private val networkStatusLiveData = MutableLiveData<Boolean>()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            networkStatusLiveData.postValue(true)
        }
        override fun onLost(network: Network) {
            networkStatusLiveData.postValue(false)
        }
    }

    fun init(application: Application) {
        connectivityManager = application.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        networkStatusLiveData.postValue(isNetworkAvailable())
    }

    fun getNetworkStatus(): LiveData<Boolean> = networkStatusLiveData

    override fun onStart(owner: LifecycleOwner) {
        try {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
        } catch (e: Exception) {
            e.reportNonFatal()
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (e: Exception) {
            e.reportNonFatal()
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}