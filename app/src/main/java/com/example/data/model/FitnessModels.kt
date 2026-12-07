package com.example.data.model

enum class DifficultyLevel(
    val displayName: String,
    val tagline: String,
    val repMultiplier: Float,
    val cycleSeconds: Float,
    val calorieMultiplier: Float
) {
    EASY(
        displayName = "Easy",
        tagline = "Steady form & gentle tempo",
        repMultiplier = 0.75f,
        cycleSeconds = 3.2f,
        calorieMultiplier = 0.85f
    ),
    INTERMEDIATE(
        displayName = "Intermediate",
        tagline = "Balanced strength & rhythm",
        repMultiplier = 1.0f,
        cycleSeconds = 2.4f,
        calorieMultiplier = 1.0f
    ),
    ADVANCE(
        displayName = "Advance",
        tagline = "Explosive power & peak endurance",
        repMultiplier = 1.35f,
        cycleSeconds = 1.7f,
        calorieMultiplier = 1.3f
    );

    companion object {
        fun fromRaw(raw: String?): DifficultyLevel =
            entries.firstOrNull { it.name == raw } ?: INTERMEDIATE
    }
}

enum class ExerciseCategory(val displayName: String) {
    DUMBBELL("Dumbbell"),
    BODYWEIGHT("Bodyweight"),
    CARDIO("Cardio"),
    YOGA_MOBILITY("Yoga & Flow");

    companion object {
        fun fromRaw(raw: String?): ExerciseCategory =
            entries.firstOrNull { it.name == raw } ?: BODYWEIGHT
    }
}

enum class ExerciseAnimationType {
    DUMBBELL_CURL,
    DUMBBELL_PRESS,
    DUMBBELL_SQUAT,
    PUSHUP,
    DIAMOND_PUSHUP,
    PLANK,
    JUMPING_JACK,
    LUNGE,
    SURYA_FLOW
}

data class Exercise(
    val id: String,
    val name: String,
    val culturalSubtitle: String,
    val category: ExerciseCategory,
    val animationType: ExerciseAnimationType,
    val recommendedLevel: DifficultyLevel,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val equipment: String,
    val caloriesPerMinute: Float,
    val defaultDurations: List<Int> = listOf(20, 60),
    val summary: String,
    val formSteps: List<String>,
    val breathingTip: String,
    val commonMistake: String,
    val benefits: List<String>,
    val phaseUpCue: String,
    val phaseDownCue: String
) {
    fun estimatedReps(durationSeconds: Int, level: DifficultyLevel): Int {
        if (animationType == ExerciseAnimationType.PLANK) return 1
        val rawReps = (durationSeconds / level.cycleSeconds).toInt()
        return rawReps.coerceAtLeast(4)
    }

    fun estimatedCalories(durationSeconds: Int, level: DifficultyLevel): Int {
        val mins = durationSeconds / 60f
        return (caloriesPerMinute * mins * level.calorieMultiplier).toInt().coerceAtLeast(3)
    }
}

data class UserProfile(
    val displayName: String = "Namaste Athlete",
    val preferredLevel: String = DifficultyLevel.INTERMEDIATE.name,
    val dailyGoalMinutes: Long = 20L,
    val totalWorkouts: Long = 0L,
    val totalSeconds: Long = 0L,
    val totalCalories: Long = 0L,
    val currentStreakDays: Long = 0L
) {
    fun levelEnum(): DifficultyLevel = DifficultyLevel.fromRaw(preferredLevel)
}

data class WorkoutLog(
    val id: Long = 0L,
    val exerciseId: String = "",
    val exerciseName: String = "",
    val category: String = ExerciseCategory.BODYWEIGHT.name,
    val difficulty: String = DifficultyLevel.INTERMEDIATE.name,
    val durationSeconds: Long = 20L,
    val repsCompleted: Long = 0L,
    val caloriesBurned: Long = 0L,
    val notes: String? = null,
    val completedAtMillis: Long = System.currentTimeMillis()
) {
    fun levelEnum(): DifficultyLevel = DifficultyLevel.fromRaw(difficulty)
    fun categoryEnum(): ExerciseCategory = ExerciseCategory.fromRaw(category)
}

data class DailySuggestion(
    val title: String,
    val reason: String,
    val exercise: Exercise,
    val suggestedDurationSec: Int,
    val suggestedLevel: DifficultyLevel
)

data class WeeklyDayStat(
    val dayLabel: String,
    val minutes: Float,
    val calories: Int,
    val sessions: Int
)

object ExerciseCatalog {
    val all: List<Exercise> = listOf(
        Exercise(
            id = "dumbbell_curl",
            name = "Dumbbell Bicep Curl",
            culturalSubtitle = "Bhuja Shakti • Arm Sculpt",
            category = ExerciseCategory.DUMBBELL,
            animationType = ExerciseAnimationType.DUMBBELL_CURL,
            recommendedLevel = DifficultyLevel.EASY,
            primaryMuscles = listOf("Biceps Brachii", "Brachialis"),
            secondaryMuscles = listOf("Forearms", "Core Stabilizers"),
            equipment = "Pair of Dumbbells (2–12 kg)",
            caloriesPerMinute = 7.5f,
            summary = "Controlled 3D elbow flexion holding dumbbells to build peak arm strength, tendon resilience, and crisp upper-body definition.",
            formSteps = listOf(
                "Stand tall with feet shoulder-width apart and dumbbells resting at your sides, palms facing forward.",
                "Pin your elbows gently near your ribs without swinging your torso.",
                "Curl both dumbbells smoothly toward shoulder height while squeezing the biceps.",
                "Lower slowly over 2 seconds to full extension for maximum muscle tension."
            ),
            breathingTip = "Exhale sharply as you curl the dumbbells up; inhale slowly on the controlled descent.",
            commonMistake = "Swinging the lower back or flaring elbows forward to lift heavier weights.",
            benefits = listOf(
                "Builds stronger biceps and grip endurance",
                "Improves shoulder and elbow joint stability",
                "Ideal for quick 20s bursts or 60s hypertrophy sets"
            ),
            phaseUpCue = "CURL UP & SQUEEZE",
            phaseDownCue = "CONTROLLED LOWER"
        ),
        Exercise(
            id = "dumbbell_press",
            name = "Dumbbell Shoulder Press",
            culturalSubtitle = "Skandha Bala • Overhead Power",
            category = ExerciseCategory.DUMBBELL,
            animationType = ExerciseAnimationType.DUMBBELL_PRESS,
            recommendedLevel = DifficultyLevel.INTERMEDIATE,
            primaryMuscles = listOf("Anterior Deltoids", "Lateral Deltoids"),
            secondaryMuscles = listOf("Triceps", "Upper Traps", "Core"),
            equipment = "Pair of Dumbbells (3–15 kg)",
            caloriesPerMinute = 9.0f,
            summary = "Vertical overhead 3D dumbbell press engineered to broaden shoulder posture, boost upper-body power, and stabilize the spine.",
            formSteps = listOf(
                "Hold dumbbells at ear height with palms facing forward and wrists neutral.",
                "Brace your core and glutes so your lower back stays neutral.",
                "Press both dumbbells straight overhead until arms are almost locked out.",
                "Lower back down to ear level with steady, balanced control."
            ),
            breathingTip = "Inhale at shoulder level, brace, and exhale forcefully as you press overhead.",
            commonMistake = "Arching the lower back excessively when fatigued.",
            benefits = listOf(
                "Strengthens shoulders, triceps, and posture",
                "Counters desk-slouch by opening thoracic alignment",
                "Great 60s endurance builder"
            ),
            phaseUpCue = "PRESS OVERHEAD",
            phaseDownCue = "LOWER TO EARS"
        ),
        Exercise(
            id = "dumbbell_squat",
            name = "Dumbbell Goblet Squat",
            culturalSubtitle = "Vajra Baithak • Lower Body",
            category = ExerciseCategory.DUMBBELL,
            animationType = ExerciseAnimationType.DUMBBELL_SQUAT,
            recommendedLevel = DifficultyLevel.INTERMEDIATE,
            primaryMuscles = listOf("Quadriceps", "Gluteus Maximus"),
            secondaryMuscles = listOf("Hamstrings", "Core", "Calves"),
            equipment = "Dumbbell(s) or Bodyweight",
            caloriesPerMinute = 10.5f,
            summary = "Deep weighted Indian Baithak-inspired squat with dumbbells held securely at chest/sides to ignite legs, glutes, and metabolic burn.",
            formSteps = listOf(
                "Stand slightly wider than shoulder-width with toes angled slightly outward.",
                "Keep your chest proud and dumbbells tucked close near your shoulders.",
                "Push hips back and bend knees until thighs reach parallel with the floor.",
                "Drive firmly through your heels to stand tall and squeeze glutes at the top."
            ),
            breathingTip = "Inhale deeply as you descend into the squat; exhale powerfully as you drive up.",
            commonMistake = "Letting knees cave inward or lifting heels off the mat.",
            benefits = listOf(
                "Highest calorie burn per minute among strength moves",
                "Builds powerful knees, hips, and athletic balance",
                "Adaptable across Easy, Intermediate, and Advance tempos"
            ),
            phaseUpCue = "DRIVE UP STRONG",
            phaseDownCue = "DEEP BAITHAK"
        ),
        Exercise(
            id = "pushup_classic",
            name = "Classic Push-Ups",
            culturalSubtitle = "Dand Push-Up • Chest & Core",
            category = ExerciseCategory.BODYWEIGHT,
            animationType = ExerciseAnimationType.PUSHUP,
            recommendedLevel = DifficultyLevel.INTERMEDIATE,
            primaryMuscles = listOf("Pectoralis Major", "Triceps"),
            secondaryMuscles = listOf("Front Deltoids", "Rectus Abdominis"),
            equipment = "Mat / Bodyweight Only",
            caloriesPerMinute = 9.5f,
            summary = "Foundational horizontal push pattern that builds sculpted chest, strong triceps, and rock-solid plank stability anywhere.",
            formSteps = listOf(
                "Place palms slightly wider than shoulder-width, fingers spread firmly on the mat.",
                "Form a straight line from head to heels by tightening core and glutes.",
                "Lower your chest smoothly toward the floor with elbows angled ~45 degrees back.",
                "Press the floor away until arms extend without locking elbows aggressively."
            ),
            breathingTip = "Inhale smoothly as your chest lowers; exhale cleanly as you push back up.",
            commonMistake = "Letting hips sag toward the mat or flaring elbows straight out to 90 degrees.",
            benefits = listOf(
                "Zero equipment needed — train anywhere",
                "Strengthens chest, arms, and deep core simultaneously",
                "Scales smoothly for 20s sprint or 60s stamina"
            ),
            phaseUpCue = "PUSH UP STRONG",
            phaseDownCue = "CHEST TO MAT"
        ),
        Exercise(
            id = "pushup_diamond",
            name = "Diamond Power Push-Up",
            culturalSubtitle = "Vajra Dand • Triceps Blast",
            category = ExerciseCategory.BODYWEIGHT,
            animationType = ExerciseAnimationType.DIAMOND_PUSHUP,
            recommendedLevel = DifficultyLevel.ADVANCE,
            primaryMuscles = listOf("Triceps Brachii", "Inner Chest"),
            secondaryMuscles = listOf("Anterior Deltoids", "Core"),
            equipment = "Mat / Bodyweight Only",
            caloriesPerMinute = 11.0f,
            summary = "High-intensity close-grip push-up variation targeting triceps horseshoe definition and inner pectoral power.",
            formSteps = listOf(
                "Bring thumbs and index fingers close beneath your chest forming a diamond shape.",
                "Lock in a rigid plank alignment from shoulders to ankles.",
                "Lower your sternum gently toward your hands while keeping elbows tucked close.",
                "Drive upward explosively through your palms to full extension."
            ),
            breathingTip = "Steady nasal inhale on the drop; crisp mouth exhale on the press.",
            commonMistake = "Placing hands too far ahead of the shoulders instead of under the chest.",
            benefits = listOf(
                "Maximum triceps activation without weights",
                "Advances upper-body pushing strength rapidly",
                "Challenges core anti-rotation stability"
            ),
            phaseUpCue = "EXPLOSIVE PRESS",
            phaseDownCue = "TUCK & LOWER"
        ),
        Exercise(
            id = "plank_hold",
            name = "Core Stability Plank",
            culturalSubtitle = "Phalakasana • Deep Core",
            category = ExerciseCategory.BODYWEIGHT,
            animationType = ExerciseAnimationType.PLANK,
            recommendedLevel = DifficultyLevel.EASY,
            primaryMuscles = listOf("Transverse Abdominis", "Rectus Abdominis"),
            secondaryMuscles = listOf("Obliques", "Lower Back", "Shoulders"),
            equipment = "Yoga Mat",
            caloriesPerMinute = 6.5f,
            summary = "Isometric full-body tension hold inspired by Phalakasana that fortifies spinal posture and deep abdominal endurance.",
            formSteps = listOf(
                "Support your body on forearms or straight palms directly beneath shoulders.",
                "Engage your navel gently toward your spine and squeeze glutes.",
                "Keep your neck neutral, gazing slightly ahead of your fingertips.",
                "Maintain steady rhythmic breathing throughout the 20s or 60s hold."
            ),
            breathingTip = "Take slow, calm 4-second inhales and 4-second exhales—never hold your breath.",
            commonMistake = "Piking hips too high or letting the lower back dip.",
            benefits = listOf(
                "Protects lower back and improves athletic posture",
                "Low-impact and joint-friendly for Easy & Advance users",
                "Builds mental grit during 60s holds"
            ),
            phaseUpCue = "BRACE & BREATHE",
            phaseDownCue = "HOLD ALIGNMENT"
        ),
        Exercise(
            id = "jumping_jacks",
            name = "Cardio Jumping Jacks",
            culturalSubtitle = "Urja Jump • Heart & Stamina",
            category = ExerciseCategory.CARDIO,
            animationType = ExerciseAnimationType.JUMPING_JACK,
            recommendedLevel = DifficultyLevel.EASY,
            primaryMuscles = listOf("Calves", "Shoulders", "Cardiovascular System"),
            secondaryMuscles = listOf("Hip Abductors", "Core"),
            equipment = "None",
            caloriesPerMinute = 11.5f,
            summary = "Rhythmic full-body cardio burst that elevates heart rate quickly, warms up joints, and torches calories in 20s or 60s.",
            formSteps = listOf(
                "Start upright with feet together and arms resting smoothly by your sides.",
                "Spring lightly onto the balls of your feet, spreading legs wider than hips.",
                "Sweep arms overhead in a wide arc until hands nearly meet.",
                "Return softly to the starting stance with knees slightly cushioned."
            ),
            breathingTip = "Keep a light, natural rhythm—exhale as arms sweep overhead.",
            commonMistake = "Landing heavily on flat heels instead of soft balls of the feet.",
            benefits = listOf(
                "Rapidly boosts circulation and warm-up readiness",
                "High calorie burn in short 20s HIIT bursts",
                "Improves coordination and agility"
            ),
            phaseUpCue = "JUMP & REACH",
            phaseDownCue = "SOFT LANDING"
        ),
        Exercise(
            id = "lunges_alt",
            name = "Alternating Power Lunges",
            culturalSubtitle = "Veer Step • Leg Balance",
            category = ExerciseCategory.BODYWEIGHT,
            animationType = ExerciseAnimationType.LUNGE,
            recommendedLevel = DifficultyLevel.INTERMEDIATE,
            primaryMuscles = listOf("Quadriceps", "Glutes"),
            secondaryMuscles = listOf("Hamstrings", "Hip Flexors", "Core"),
            equipment = "Bodyweight or Light Dumbbells",
            caloriesPerMinute = 9.0f,
            summary = "Single-leg warrior-inspired lunge movement that corrects left-right strength imbalances and builds dynamic hip mobility.",
            formSteps = listOf(
                "Stand tall with hands on hips or holding light dumbbells at your sides.",
                "Step one foot forward cleanly and lower hips until both knees form 90° angles.",
                "Keep your front knee aligned over your mid-foot, torso upright.",
                "Push off the front heel to return and alternate legs smoothly."
            ),
            breathingTip = "Inhale as you step and lower; exhale as you drive back to standing.",
            commonMistake = "Stepping too narrowly like a tightrope or letting the front knee shoot past toes.",
            benefits = listOf(
                "Builds unilateral leg power and athletic balance",
                "Stretches tight hip flexors from prolonged sitting",
                "Sculpts glutes and thighs effectively"
            ),
            phaseUpCue = "DRIVE BACK UP",
            phaseDownCue = "90° LUNGE DROP"
        ),
        Exercise(
            id = "surya_flow",
            name = "Surya Namaskar Flow",
            culturalSubtitle = "Namaste India • Sun Mobility",
            category = ExerciseCategory.YOGA_MOBILITY,
            animationType = ExerciseAnimationType.SURYA_FLOW,
            recommendedLevel = DifficultyLevel.EASY,
            primaryMuscles = listOf("Full Spine", "Shoulders", "Hamstrings"),
            secondaryMuscles = listOf("Core", "Hip Flexors", "Chest"),
            equipment = "Yoga Mat",
            caloriesPerMinute = 7.0f,
            summary = "Culturally rooted Namaste-to-Sun-Salutation mobility sequence combining mindful Pranamasana poise, overhead stretch, and forward hinge.",
            formSteps = listOf(
                "Begin in Pranamasana with palms pressed together gently at heart center (Namaste).",
                "Inhale and sweep arms upward into Hasta Uttanasana, lifting the chest toward the sky.",
                "Exhale and hinge gracefully from the hips into a soft forward fold.",
                "Rise back through center with fluid breath and grounded balance."
            ),
            breathingTip = "Synchronize every arc with deep Ujjayi nasal breathing—inhale up, exhale fold.",
            commonMistake = "Rushing through transitions or rounding the upper back stiffly.",
            benefits = listOf(
                "Calms the nervous system and awakens morning energy",
                "Improves shoulder, spine, and hamstring flexibility",
                "Honors traditional Indian mindful strength practice"
            ),
            phaseUpCue = "NAMASTE & RISE",
            phaseDownCue = "GRACEFUL FOLD"
        )
    )

    fun byId(id: String): Exercise = all.firstOrNull { it.id == id } ?: all.first()
}
