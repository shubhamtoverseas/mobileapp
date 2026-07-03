package ai.maidmatch.models

import ai.maidmatch.interfaces.FileUploadInterface
import android.graphics.Bitmap
import java.io.File

class MyExtraData {

    var file: File? = null
    var type: String? = null

    var fileUploadInterface: FileUploadInterface? = null

    var roleModel : RolesResponse? = null
    var listRoles: ArrayList<RolesResponse>? = null
    var data: String = ""

    var valueInt : Int? = null

    var layout : Int = 0
    var orientation : Int = 0
    var layout1 : Int = 0

    var layout2 : Int = 0

    var orientation1 : Int = 0

    var bitmap: Bitmap? = null
    var chatType: String = ""
    var mediaType: String = ""
    var message: String = ""
    var fileExtension: String = ""
    var previewUrl : String = ""
    var signedUrl : String = ""

    var contactPath : String = ""

}
fun MyExtraData.toSerializable(): MyExtraDataSerializable {
    return MyExtraDataSerializable(
        type = this.type,
        data = this.data,
        valueInt = this.valueInt,
        layout = this.layout,
        orientation = this.orientation,
        layout1 = this.layout1,
        layout2 = this.layout2,
        orientation1 = this.orientation1,
        chatType = this.chatType,
        mediaType = this.mediaType,
        message = this.message,
        fileExtension = this.fileExtension,
        previewUrl = this.previewUrl,
        signedUrl = this.signedUrl,
        contactPath = this.contactPath,
        roleModel = this.roleModel,
        listRoles = this.listRoles
    )
}
fun MyExtraDataSerializable.toOriginal(): MyExtraData {
    val data = MyExtraData()
    data.type = this.type
    data.data = this.data
    data.valueInt = this.valueInt
    data.layout = this.layout
    data.orientation = this.orientation
    data.layout1 = this.layout1
    data.layout2 = this.layout2
    data.orientation1 = this.orientation1
    data.chatType = this.chatType
    data.mediaType = this.mediaType
    data.message = this.message
    data.fileExtension = this.fileExtension
    data.previewUrl = this.previewUrl
    data.signedUrl = this.signedUrl
    data.contactPath = this.contactPath
    data.roleModel = this.roleModel
    data.listRoles = this.listRoles?.let { ArrayList(it) }
    return data
}

