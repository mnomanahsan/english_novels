package com.novels.book.stories.View_mode

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novels.book.stories.models.NovelsList
import com.novels.book.stories.repository.NovelsNetworkRepository
import com.novels.book.stories.response_class.Response
import com.novels.book.stories.utils.FirebaseUtils
import kotlinx.coroutines.launch

class NovelsListViewModel(private val repo: NovelsNetworkRepository) : ViewModel() {

//    val apikey = FirebaseUtils.Api_key.toString()
    private val _NovelsData= MutableLiveData<Response<List<NovelsList>>>()
    val NovelsListLD get()  =_NovelsData

    fun loadNovelsList(id: Int) {

        val apikey = FirebaseUtils.Api_key

        if (apikey.isNullOrBlank()) {
            _NovelsData.value = Response.Error(
                IllegalStateException(
                    "Configuration load nahi hui. Dobara try karein."
                )
            )
            return
        }
        _NovelsData.value= Response.Loading()

        viewModelScope.launch {
            try {
                val data=repo.loadNovelsList(apikey,id)
                _NovelsData.value= Response.Success(data)
            }catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _NovelsData.value= Response.Error(e)
            }
        }
    }
}