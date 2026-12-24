package com.novels.book.stories.View_mode

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novels.book.stories.models.NovelDetails
import com.novels.book.stories.repository.NovelsNetworkRepository
import com.novels.book.stories.response_class.Response
import com.novels.book.stories.utils.FirebaseUtils
import kotlinx.coroutines.launch

class NovelDetailViewModel(private val repo: NovelsNetworkRepository) : ViewModel() {

//    val apikey = FirebaseUtils.Api_key.toString()
    private val _NovelDetails= MutableLiveData<Response<NovelDetails>>()
    val NovelsDetailLD get()  =_NovelDetails

    fun loadNovelDetail(id: Int) {

        val apikey = FirebaseUtils.Api_key

        if (apikey.isNullOrBlank()) {
            _NovelDetails.value = Response.Error(
                IllegalStateException(
                    "Configuration load nahi hui. Dobara try karein."
                )
            )
            return
        }
        _NovelDetails.value= Response.Loading()

        viewModelScope.launch {
            try {
                val data=repo.loadNovelDetails(apikey,id)
                _NovelDetails.value= Response.Success(data)
            }catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _NovelDetails.value= Response.Error(e)
            }
        }
    }
}