<?php
error_reporting(E_ALL);
ini_set('display_errors', 0);
ini_set('log_errors', 1);
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

header('Content-Type: application/json; charset=utf-8');

try {
    $conn = new mysqli("localhost", "root", "", "sproutly_db");
    $conn->set_charset("utf8mb4");

    $gardenId = intval($_GET["gardenId"] ?? 0);
    if ($gardenId <= 0) {
        http_response_code(400);
        echo json_encode(["status"=>"error","message"=>"gardenId em falta"], JSON_UNESCAPED_UNICODE);
        exit;
    }

    $stmt = $conn->prepare("
        SELECT
            u.id AS userId,
            u.name AS name,
            u.email AS email,
            gm.points AS points
        FROM garden_members gm
        JOIN users u ON u.id = gm.user_id
        WHERE gm.garden_id = ?
        ORDER BY gm.points DESC, u.name ASC
    ");
    $stmt->bind_param("i", $gardenId);
    $stmt->execute();
    $res = $stmt->get_result();

    $members = [];
    while ($row = $res->fetch_assoc()) {
        $members[] = $row;
    }

    $stmt->close();
    $conn->close();

    echo json_encode(["status"=>"success","members"=>$members], JSON_UNESCAPED_UNICODE);
    exit;

} catch (Throwable $e) {
    http_response_code(500);
    echo json_encode(["status"=>"error","message"=>$e->getMessage()], JSON_UNESCAPED_UNICODE);
    exit;
}
