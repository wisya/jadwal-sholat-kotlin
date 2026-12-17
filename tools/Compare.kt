import id.my.ionlinestudio.jadwalsholatindonesia.data.*
import java.io.File
import java.time.LocalDate

// Run from the project root with a tiered CSV exported by jadwal-sholat-api.
fun main(args: Array<String>) {
    val schedules = Schedules { File("app/src/main/assets", it).inputStream() }
    val cities = schedules.cities.associateBy { it.id }
    var count = 0
    File(args.single()).bufferedReader().useLines { lines ->
        lines.drop(1).forEach { line ->
            val cols = line.split(',')
            val place = cities.getValue(cols.first())
            val date = LocalDate.parse(cols[cols.size - 9])
            val actual = Tiered.minutes(place, date)
            cols.takeLast(8).forEachIndexed { i, t ->
                check(actual[i] == t.take(2).toInt() * 60 + t.takeLast(2).toInt()) {
                    "$line index=$i actual=${actual[i]}"
                }
                count++
            }
        }
    }
    check(count > 0)
    println("$count values matched")
}
