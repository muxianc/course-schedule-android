# Room entity enums - prevent R8 from renaming enum constants used by TypeConverters
-keep enum com.example.courseschedule.data.local.WeekType { *; }
-keep enum com.example.courseschedule.data.local.CourseStatus { *; }
