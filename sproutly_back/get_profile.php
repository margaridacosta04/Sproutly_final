<?php
header('Content-Type: application/json; charset=utf-8');
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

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
            id,
            name,
            email,
            role,
            COALESCE(profile_image_url, '') AS profile_image_url,
            COALESCE(bio, '') AS bio
        FROM users
        WHERE id = ?
        LIMIT 1
    ");
    $stmt->bind_param("i", $userId);
    $stmt->execute();
    $user = $stmt->get_result()->fetch_assoc();

    if (!$user) {
        http_response_code(404);
        echo json_encode(["status"=>"error","message"=>"Utilizador não encontrado"], JSON_UNESCAPED_UNICODE);
        exit;
    }

    echo json_encode(["status"=>"success","user"=>$user], JSON_UNESCAPED_UNICODE);

} catch (Throwable $e) {
    http_response_code(500);
    echo json_encode([
        "status" => "error",
        "message" => $e->getMessage(),
        "file" => basename($e->getFile()),
        "line" => $e->getLine()
    ], JSON_UNESCAPED_UNICODE);
}
