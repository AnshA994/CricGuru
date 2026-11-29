    package com.cricguru.app.data

    import androidx.room.Dao
    import androidx.room.Insert
    import androidx.room.Query

    @Dao
    interface PracticePlanDao {

        @Insert
        suspend fun addPlan(plan: PracticePlan)

        @Query("SELECT * FROM practice_plans ORDER BY plannedDate ASC")
        suspend fun getAllPlans(): List<PracticePlan>

        @Query("UPDATE practice_plans SET isCompleted = :completed WHERE id = :planId")
        suspend fun updateCompletion(planId: Int, completed: Boolean)

        @Query("DELETE FROM practice_plans WHERE id = :planId")
        suspend fun deletePlan(planId: Int)
    }