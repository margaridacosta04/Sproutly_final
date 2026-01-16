<?php
error_reporting(E_ALL);
ini_set('display_errors', 0);
ini_set('log_errors', 1);
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

header('Content-Type: application/json; charset=utf-8');

try {
    $conn = new mysqli("localhost", "root", "", "sproutly_db");
    $conn->set_charset("utf8mb4");

    $userId = isset($_GET["user_id"]) ? intval($_GET["user_id"]) : 0;
    if ($userId <= 0) {
        http_response_code(400);
        echo json_encode(["status"=>"error","message"=>"user_id inválido"]);
        exit();
    }

    $stmt = $conn->prepare("
        SELECT
            id,
            user_id,
            title,
            message,
            type,
            COALESCE(related_garden_id, 0) AS gardenId,
            COALESCE(related_join_request_id, 0) AS joinRequestId,
            created_at
        FROM notifications
        WHERE user_id = ?
        ORDER BY id DESC
    ");
    $stmt->bind_param("i", $userId);
    $stmt->execute();
    $res = $stmt->get_result();

    $arr = [];
    while ($row = $res->fetch_assoc()) {
        $arr[] = [
            "id" => (int)$row["id"],
            "type" => $row["type"], // INFO | ACTION
            "title" => $row["title"],
            "message" => $row["message"],
            "gardenId" => (int)$row["gardenId"],
            "joinRequestId" => (int)$row["joinRequestId"],
            "createdAt" => $row["created_at"]
        ];
    }

    echo json_encode(["status"=>"success","notifications"=>$arr], JSON_UNESCAPED_UNICODE);

} catch (Throwable $e) {
    http_response_code(500);
    echo json_encode([
        "status" => "error",
        "where" => "get_notifications.php",
        "message" => $e->getMessage()
    ], JSON_UNESCAPED_UNICODE);
}
