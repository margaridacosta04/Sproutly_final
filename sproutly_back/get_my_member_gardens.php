<?php
error_reporting(E_ALL);
ini_set('display_errors', 0);
ini_set('log_errors', 1);
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

header('Content-Type: application/json; charset=utf-8');

try {
    $conn = new mysqli("localhost", "root", "", "sproutly_db");
    $conn->set_charset("utf8mb4");

    $userId = intval($_GET["user_id"] ?? 0);
    if ($userId <= 0) {
        http_response_code(400);
        echo json_encode(["status"=>"error","message"=>"user_id em falta"], JSON_UNESCAPED_UNICODE);
        exit;
    }

    $stmt = $conn->prepare("
        SELECT
            g.id,
            g.name,
            g.status,
            g.photo_url AS photoUrl
        FROM garden_members gm
        JOIN gardens g ON g.id = gm.garden_id
        WHERE gm.user_id = ?
          AND (g.status IS NULL OR g.status = 'ACTIVE')
        ORDER BY gm.joined_at DESC, g.name ASC
    ");
    $stmt->bind_param("i", $userId);
    $stmt->execute();
    $res = $stmt->get_result();

    $gardens = [];
    while ($row = $res->fetch_assoc()) {
        $gardens[] = $row;
    }

    $stmt->close();
    $conn->close();

    echo json_encode(["status"=>"success","gardens"=>$gardens], JSON_UNESCAPED_UNICODE);
    exit;

} catch (Throwable $e) {
    http_response_code(500);
    echo json_encode(["status"=>"error","message"=>$e->getMessage()], JSON_UNESCAPED_UNICODE);
    exit;
}
