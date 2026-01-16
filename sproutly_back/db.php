<?php
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

function db() {
    $conn = new mysqli("localhost", "root", "", "sproutly_db");
    $conn->set_charset("utf8mb4");
    return $conn;
}
