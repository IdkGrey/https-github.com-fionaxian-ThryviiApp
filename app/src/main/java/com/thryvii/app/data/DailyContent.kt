package com.thryvii.app.data

import java.util.TimeZone

/**
 * The quote and journal prompts of the day. They change at midnight in the phone's time zone, in
 * order, and everyone sees the same ones on the same date. To add more, add lines to the lists.
 */
object DailyContent {

    /** Used when a quest asks for something specific, whatever the day. */
    const val WEATHER_PROMPT = "Draw today's weather"
    const val MEMORY_PROMPT = "Write about your favorite memory"

    fun quote(day: Long = today()): String = quotes.onDay(day)
    fun writingPrompt(day: Long = today()): String = writingPrompts.onDay(day)
    fun drawingPrompt(day: Long = today()): String = drawingPrompts.onDay(day)

    /** Days since January 1, 1970 in the phone's time zone. */
    fun today(
        now: Long = System.currentTimeMillis(),
        zone: TimeZone = TimeZone.getDefault()
    ): Long = (now + zone.getOffset(now)).floorDiv(MILLIS_PER_DAY)

    private fun List<String>.onDay(day: Long): String = this[day.mod(size)]

    private const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L

    private val quotes = listOf(
        "Small steps still move you forward.",
        "Grow at your own pace.",
        "Even the tallest tree began as a seed.",
        "Rest is part of growing.",
        "You don't have to bloom every day.",
        "A little care goes a long way.",
        "Today is a good day to begin again.",
        "Be as kind to yourself as you are to a friend.",
        "Rain helps the garden too.",
        "Notice one good thing, then another.",
        "Roots grow even when no one is watching.",
        "Your story is still being written.",
        "Breathe in. Breathe out. Start there.",
        "Progress can be quiet.",
        "Every garden starts with patience.",
        "It's okay to take up space.",
        "What you water will grow.",
        "You have made it through hard days before.",
        "Let today be enough.",
        "Curiosity is a kind of courage.",
        "Slow mornings count too.",
        "Plant kindness and see what comes up.",
        "You can change your mind and still be you.",
        "Not every seed sprouts, and you plant anyway.",
        "Joy can be very small.",
        "Leave room for sunlight.",
        "Asking for help is a strong thing to do.",
        "The sky clears, one cloud at a time.",
        "Good things take root slowly.",
        "You are allowed to be a beginner.",
        "Tomorrow has room for you."
    )

    private val writingPrompts = listOf(
        "What made you smile today?",
        "What are you most grateful for right now?",
        "Describe a place where you feel calm.",
        "What is something you learned this week?",
        "Write a thank-you note to someone.",
        "What would your perfect day look like?",
        "What is a small win you had lately?",
        "Describe today using only your five senses.",
        "What song fits your mood today, and why?",
        "What are you looking forward to?",
        "Write a letter to yourself one year from now.",
        "What is something kind someone did for you?",
        "What do you like about yourself?",
        "Describe your favorite season.",
        "What is a skill you would love to learn?",
        "What helps you relax after a long day?",
        "Write about a friend who makes life better.",
        "What is the best meal you ever had?",
        "What would you tell your younger self?",
        "What made today different from yesterday?",
        "Describe a view you never get tired of.",
        "What is something you are proud of?",
        "Where would you go if you could travel anywhere?",
        "What is a habit you want to grow?",
        "Write about a time you were brave.",
        "What is your favorite way to spend a rainy day?",
        "What question have you been thinking about?",
        "What tradition means a lot to you?",
        "What does home feel like to you?",
        "What can you let go of today?",
        "What is one thing you want to do tomorrow?"
    )

    private val drawingPrompts = listOf(
        "Draw your favorite animal",
        "Draw how you feel as a color or shape",
        "Draw what you can see from your window",
        "Draw your favorite food",
        "Draw a plant you would love to grow",
        "Draw a place where you feel happy",
        "Draw your dream garden",
        "Draw something that made you smile",
        "Draw a tiny house for a garden gnome",
        "Draw the sky right now",
        "Draw something you use every day",
        "Draw an imaginary creature",
        "Draw your favorite season",
        "Draw a pattern using only circles",
        "Draw a cozy reading corner",
        "Draw your favorite pair of shoes",
        "Draw a cup of something warm",
        "Draw a garden at night",
        "Draw something round",
        "Draw a gift you would give a friend",
        "Draw your favorite flower",
        "Draw a boat and where it is going",
        "Draw a bug with unusual wings",
        "Draw a memory from this week",
        "Draw a tree in the wind",
        "Draw a door to somewhere magical",
        "Draw a fruit with a funny face",
        "Draw a map of your day",
        "Draw something using only straight lines",
        "Draw a bird on a branch",
        "Draw what calm looks like"
    )
}
