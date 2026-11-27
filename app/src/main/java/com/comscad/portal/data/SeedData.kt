package com.comscad.portal.data

import com.comscad.portal.data.model.Course
import com.comscad.portal.data.model.Instructor

/** Same starter data as the website (src/data/initialSeedData.js). Used only when the database is empty. */
object SeedData {
    val courses = listOf(
        Course(
            id = "course-dsa", code = "CSC211", title = "Data Structures & Algorithms", abbreviation = "DSA",
            aliases = listOf("dsa", "ds", "algo", "algorithms", "data structure", "data structures"),
            department = "Computer Engineering (CE)", semester = 3, creditHours = 4,
            description = "Arrays, Linked Lists, Stacks, Queues, Trees, Graphs, Sorting, and Algorithm Complexity.",
            iconName = "Code", instructorIds = listOf("inst-asif", "inst-sarah", "inst-ali")
        ),
        Course(
            id = "course-oop", code = "CSC241", title = "Object Oriented Programming", abbreviation = "OOP",
            aliases = listOf("oop", "oops", "cpp", "object oriented", "object oriented programming"),
            department = "Computer Engineering (CE)", semester = 2, creditHours = 4,
            description = "Classes, Objects, Inheritance, Polymorphism, Abstraction, Interfaces, and Exception Handling.",
            iconName = "Box", instructorIds = listOf("inst-asif", "inst-hassan")
        ),
        Course(
            id = "course-db", code = "CSC371", title = "Database Systems", abbreviation = "DBS",
            aliases = listOf("db", "dbs", "dbms", "sql", "database", "database systems"),
            department = "Computer Engineering (CE)", semester = 4, creditHours = 4,
            description = "Relational Database Design, ER Diagrams, SQL Queries, Normalization, and Transactions.",
            iconName = "Database", instructorIds = listOf("inst-usman", "inst-sarah")
        ),
        Course(
            id = "course-os", code = "CSC322", title = "Operating Systems", abbreviation = "OS",
            aliases = listOf("os", "opsys", "operating system", "operating systems"),
            department = "Computer Engineering (CE)", semester = 4, creditHours = 4,
            description = "Process Management, Threads, CPU Scheduling, Memory Management, and File Systems.",
            iconName = "Cpu", instructorIds = listOf("inst-ali", "inst-hassan")
        ),
        Course(
            id = "course-se", code = "SWE301", title = "Software Engineering Requirements", abbreviation = "SE",
            aliases = listOf("se", "sre", "req", "software engineering", "requirements"),
            department = "Computer Engineering (CE)", semester = 5, creditHours = 3,
            description = "Software Development Life Cycle, Agile Methodologies, Requirements Gathering, and UML.",
            iconName = "Layers", instructorIds = listOf("inst-fatima", "inst-usman")
        ),
        Course(
            id = "course-la", code = "MTH104", title = "Linear Algebra & Differential Equations", abbreviation = "LA",
            aliases = listOf("la", "mth", "math", "linear algebra", "diff eq"),
            department = "Electrical Engineering (EE)", semester = 1, creditHours = 3,
            description = "Matrices, Vector Spaces, Eigenvalues, Determinants, and First Order Differential Equations.",
            iconName = "Sigma", instructorIds = listOf("inst-tariq")
        ),
        Course(
            id = "course-cn", code = "CSC340", title = "Computer Networks", abbreviation = "CN",
            aliases = listOf("cn", "net", "networks", "computer networks"),
            department = "Electrical & Electronics Engineering (EEE)", semester = 5, creditHours = 4,
            description = "OSI Model, TCP/IP, Routing Algorithms, IP Addressing, Subnetting, and Network Security.",
            iconName = "Globe", instructorIds = listOf("inst-ali", "inst-asif")
        ),
        Course(
            id = "course-ai", code = "CSC461", title = "Artificial Intelligence", abbreviation = "AI",
            aliases = listOf("ai", "ml", "artificial intelligence"),
            department = "Electrical & Electronics Engineering (EEE)", semester = 6, creditHours = 3,
            description = "Search Strategies, Knowledge Representation, Machine Learning, Neural Networks, and NLP.",
            iconName = "Brain", instructorIds = listOf("inst-sarah", "inst-fatima")
        )
    )

    val instructors = listOf(
        Instructor(
            id = "inst-asif", name = "Dr. Muhammad Asif", title = "Associate Professor", department = "Computer Engineering (CE)",
            email = "m.asif@comsats.edu.pk", rating = 4.9, avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150&auto=format&fit=crop&q=80",
            bio = "Specialist in Computer Engineering, Advanced Algorithms, and Parallel Systems."
        ),
        Instructor(
            id = "inst-sarah", name = "Dr. Sarah Ahmed", title = "Assistant Professor", department = "Electrical Engineering (EE)",
            email = "sarah.ahmed@comsats.edu.pk", rating = 4.8, avatarUrl = "https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?w=150&auto=format&fit=crop&q=80",
            bio = "Researcher in AI, Embedded Systems, and Database Architecture."
        ),
        Instructor(
            id = "inst-ali", name = "Engr. Ali Raza", title = "Lecturer", department = "Computer Engineering (CE)",
            email = "ali.raza@comsats.edu.pk", rating = 4.7, avatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150&auto=format&fit=crop&q=80",
            bio = "Focuses on Operating Systems, Computer Networks, and Microcontroller Interfacing."
        ),
        Instructor(
            id = "inst-hassan", name = "Prof. Hassan Mahmood", title = "Senior Lecturer", department = "Computer Engineering (CE)",
            email = "hassan.m@comsats.edu.pk", rating = 4.6, avatarUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150&auto=format&fit=crop&q=80",
            bio = "Passionate about Object Oriented Analysis, Design Patterns, and Embedded C++."
        ),
        Instructor(
            id = "inst-usman", name = "Dr. Usman Khalid", title = "Associate Professor", department = "Electrical & Electronics Engineering (EEE)",
            email = "usman.khalid@comsats.edu.pk", rating = 4.8, avatarUrl = "https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?w=150&auto=format&fit=crop&q=80",
            bio = "Expert in Signal Processing, Electronics, and Control Systems."
        ),
        Instructor(
            id = "inst-fatima", name = "Dr. Fatima Noor", title = "Assistant Professor", department = "Electrical & Electronics Engineering (EEE)",
            email = "fatima.noor@comsats.edu.pk", rating = 4.9, avatarUrl = "https://images.unsplash.com/photo-1580489944761-15a19d654956?w=150&auto=format&fit=crop&q=80",
            bio = "Research expertise in Circuit Analysis, Power Systems, and Deep Learning."
        ),
        Instructor(
            id = "inst-tariq", name = "Prof. Tariq Jameel", title = "Professor", department = "Electrical Engineering (EE)",
            email = "tariq.jameel@comsats.edu.pk", rating = 4.7, avatarUrl = "https://images.unsplash.com/photo-1519085360753-af0119f7cbe7?w=150&auto=format&fit=crop&q=80",
            bio = "Senior Engineering Mathematics & Signals Professor with 20+ years of experience."
        )
    )
}
