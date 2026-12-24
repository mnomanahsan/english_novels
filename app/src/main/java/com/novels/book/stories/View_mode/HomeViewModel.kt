package com.novels.book.stories.View_mode

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novels.book.stories.models.HomeCategory
import com.novels.book.stories.models.NovelsList
import com.novels.book.stories.repository.NovelsNetworkRepository
import com.novels.book.stories.response_class.Response
import com.novels.book.stories.utils.FirebaseUtils
import kotlinx.coroutines.launch

class HomeViewModel(private val repo: NovelsNetworkRepository) : ViewModel() {

//    val apikey = FirebaseUtils.Api_key.toString()
    private val homeCategData= MutableLiveData<Response<List<HomeCategory>>>()
    val homecategLD get() = homeCategData


    fun load_home() {
        val apikey = FirebaseUtils.Api_key

        if (apikey.isNullOrBlank()) {
            homeCategData.value = Response.Error(
                IllegalStateException(
                    "Configuration load nahi hui. Internet connect karke retry karein."
                )
            )
            return
        }

        homeCategData.value= Response.Loading()
        viewModelScope.launch {
            try {
                val data=repo.loadHomeCategs(apikey)
                homeCategData.value= Response.Success(data)
            }
            catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception){
                homeCategData.value= Response.Error(e)
            }
        }
    }



    private val searchdata= MutableLiveData<Response<List<NovelsList>>>()
    val searchLD get() = searchdata

    fun searchNovel(query: String){

        val apikey = FirebaseUtils.Api_key

        if (apikey.isNullOrBlank()) {
            searchdata.value = Response.Error(
                IllegalStateException(
                    "Configuration load nahi hui. Dobara try karein."
                )
            )
            return
        }
        searchdata.value= Response.Loading()
        viewModelScope.launch {
            try {
                val data=repo.searchNovels(apikey,query)
                searchdata.value= Response.Success(data)
            }catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception){
                searchdata.value= Response.Error(e)
            }
        }
    }


}