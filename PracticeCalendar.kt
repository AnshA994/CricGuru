

package com.cricguru.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cricguru.app.data.PracticePlan
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.background
import com.cricguru.app.data.AcademyPracticeSession

data class AcademyCalendarEvent(
    val id: String = "",
    val title: String = "",
    val type: String = "",
    val opponentOrLevel: String = "",
    val venue: String = "",
    val eventDate: String = "",
    val registrationDeadline: String = "",
    val playerIds: List<String> = emptyList()
)

private fun parseAcademyEventDate(dateText: String): Long? {
    return try {
        val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        formatter.isLenient = false
        formatter.parse(dateText)?.time
    } catch (e: Exception) {
        null
    }
}
@Composable
fun PracticeCalendar(
    plans: List<AcademyPracticeSession>,
    academyEvents: List<AcademyCalendarEvent>,
    selectedDate: Long,
    onDateClick: (Long) -> Unit
) {
    var displayedMonth by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
            }
        )
    }

    val year = displayedMonth.get(Calendar.YEAR)
    val month = displayedMonth.get(Calendar.MONTH)

    val monthName = remember(year, month) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault())
            .format(displayedMonth.time)
    }

    val days = remember(year, month) {
        val firstDay = Calendar.getInstance().apply {
            set(year, month, 1)
        }

        val totalDays = firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)
        val startingDay = firstDay.get(Calendar.DAY_OF_WEEK) - 1

        val result = mutableListOf<Calendar?>()

        repeat(startingDay) {
            result.add(null)
        }

        for (day in 1..totalDays) {
            result.add(
                Calendar.getInstance().apply {
                    set(year, month, day)
                }
            )
        }

        while (result.size % 7 != 0) {
            result.add(null)
        }

        result
    }

    val today = Calendar.getInstance()

    val selectedCalendar = Calendar.getInstance().apply {
        timeInMillis = selectedDate
    }

    val selectedDateYear = selectedCalendar.get(Calendar.YEAR)
    val selectedDateDay = selectedCalendar.get(Calendar.DAY_OF_YEAR)

    val blue = Color(0xFF1677FF)
    val white = Color(0xFFFFFFFF)
    val lightGrey = Color(0xFFB8C2D1)
    val darkCard = Color(0xFF151C2A)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0D111B), RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        // Month navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            TextButton(
                onClick = {
                    displayedMonth = (displayedMonth.clone() as Calendar).apply {
                        add(Calendar.MONTH, -1)
                    }
                }
            ) {
                Text("‹ Previous", color = blue)
            }

            Text(
                text = monthName,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = white
            )

            TextButton(
                onClick = {
                    displayedMonth = (displayedMonth.clone() as Calendar).apply {
                        add(Calendar.MONTH, 1)
                    }
                }
            ) {
                Text("Next ›", color = blue)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Weekday headings
        Row {
            listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
                .forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        color = blue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
        }

        Spacer(Modifier.height(6.dp))

        // Calendar grid
        days.chunked(7).forEach { week ->
            Row {
                week.forEach { day ->
                    if (day == null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(82.dp)
                                .padding(1.dp)
                        )
                    } else {
                        val date = day.timeInMillis

                        val dayPlans = plans.filter { plan ->
                            val planDate = Calendar.getInstance().apply {
                                timeInMillis = plan.plannedDate
                            }

                            planDate.get(Calendar.YEAR) == day.get(Calendar.YEAR) &&
                                    planDate.get(Calendar.DAY_OF_YEAR) == day.get(Calendar.DAY_OF_YEAR)
                        }

                        val dayEvents = academyEvents.filter { event ->
                            val eventTime = parseAcademyEventDate(event.eventDate)

                            if (eventTime == null) {
                                false
                            } else {
                                val eventCalendar = Calendar.getInstance().apply {
                                    timeInMillis = eventTime
                                }

                                eventCalendar.get(Calendar.YEAR) == day.get(Calendar.YEAR) &&
                                        eventCalendar.get(Calendar.DAY_OF_YEAR) == day.get(Calendar.DAY_OF_YEAR)
                            }
                        }

                        val isToday =
                            day.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                                    day.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)

                        val isSelected =
                            day.get(Calendar.YEAR) == selectedDateYear &&
                                    day.get(Calendar.DAY_OF_YEAR) == selectedDateDay

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(82.dp)
                                .padding(1.dp)
                                .background(
                                    color = if (isSelected) blue else darkCard,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    onDateClick(date)
                                }
                                .padding(4.dp)
                        ) {
                            Text(
                                text = day.get(Calendar.DAY_OF_MONTH).toString(),
                                color = when {
                                    isSelected -> white
                                    isToday -> Color(0xFF66B2FF)
                                    else -> white
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )

                            dayPlans.take(2).forEach { plan ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 3.dp)
                                        .height(17.dp)
                                ) {
                                    Surface(
                                        color = when (plan.activity) {
                                            "Batting" -> Color(0xFF4D78B8)
                                            "Bowling" -> Color(0xFF438C69)
                                            "Fielding" -> Color(0xFF9870B5)
                                            else -> Color(0xFFB27B3E)
                                        },
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Text(
                                            text = plan.title,
                                            modifier = Modifier.padding(
                                                horizontal = 3.dp,
                                                vertical = 1.dp
                                            ),
                                            fontSize = 7.sp,
                                            color = white,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            dayEvents.take(2).forEach { event ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 3.dp)
                                        .height(17.dp)
                                ) {
                                    Surface(
                                        color = if (event.type == "MATCH") {
                                            Color(0xFF2876C7)
                                        } else {
                                            Color(0xFF9870B5)
                                        },
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Text(
                                            text = if (event.type == "MATCH") {
                                                "M: ${event.title}"
                                            } else {
                                                "T: ${event.title}"
                                            },
                                            modifier = Modifier.padding(
                                                horizontal = 3.dp,
                                                vertical = 1.dp
                                            ),
                                            fontSize = 7.sp,
                                            color = white,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (dayPlans.size > 2) {
                                Text(
                                    text = "+${dayPlans.size - 2} more",
                                    color = lightGrey,
                                    fontSize = 7.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
