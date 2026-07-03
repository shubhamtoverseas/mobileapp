package ai.maidmatch.utils

class DutySelectionState {
    companion object {
         var isAllUnSelectedChildDuties: Boolean = false
         var isAllUnSelectedElderlyDuties: Boolean = false
         var isAllUnSelectedHouseHoldChores: Boolean = false
         var selectedHouseholdChoresIds:String? = ""
         var selectedChildCareDutiesIds:String? = ""
         var selectedChildAgeListIds:String? = null
         var selectedElderlyCareDutiesIds:String? = ""
         var selectedHouseholdChores = ArrayList<Int>()
         var selectedChildCareDuties = ArrayList<Int>()
         var selectedChildAgeList = ArrayList<Int>()
         var selectedElderlyCareDuties = ArrayList<Int>()
         var savedAgeOfElder: Int = 0

        fun reset() {
            isAllUnSelectedChildDuties = false
            isAllUnSelectedElderlyDuties = false
            isAllUnSelectedHouseHoldChores = false
            selectedHouseholdChoresIds = ""
            selectedChildCareDutiesIds = ""
            selectedChildAgeListIds = null
            selectedElderlyCareDutiesIds = ""
            savedAgeOfElder = 0
            selectedHouseholdChores.clear()
            selectedChildCareDuties.clear()
            selectedChildAgeList.clear()
            selectedElderlyCareDuties.clear()
        }
    }
}