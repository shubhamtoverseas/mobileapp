package ai.maidmatch.interfaces

import ai.maidmatch.models.MyExtraData

interface IDialog {
    fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData)
}
