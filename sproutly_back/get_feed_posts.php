<?php
header('Content-Type: application/json; charset=utf-8');
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

try {
    $conn = new mysqli("localhost", "root", "", "sproutly_db");
    $conn->set_charset("utf8mb4");

    // opcional: filtrar por gardenId (se quiseres)
    $gardenId = intval($_GET["gardenId"] ?? 0);

    if ($gardenId > 0) {
        // Feed de uma horta
        $stmt = $conn->prepare("
            SELECT
                p.id,
                p.user_id,
                u.name AS user_name,
                p.garden_id,
                g.name AS garden_name,
                p.caption,
                p.image_url,
                p.created_at
            FROM posts p
            JOIN users u ON u.id = p.user_id
            JOIN gardens g ON g.id = p.garden_id
            WHERE p.garden_id = ?
            ORDER BY p.created_at DESC
            LIMIT 100
        ");
        $stmt->bind_param("i", $gardenId);
    } else {
        // Feed geral
        $stmt = $conn->prepare("
            SELECT
                p.id,
                p.user_id,
                u.name AS user_name,
                p.garden_id,
                g.name AS garden_name,
                p.caption,
                p.image_url,
                p.created_at
            FROM posts p
            JOIN users u ON u.id = p.user_id
            JOIN gardens g ON g.id = p.garden_id
            ORDER BY p.created_at DESC
            LIMIT 100
        ");
    }

    $stmt->execute();
    $res = $stmt->get_result();

    $posts = [];
    while ($row = $res->fetch_assoc()) {
        $posts[] = $row;
    }
    $stmt->close();

    echo json_encode(["status" => "success", "posts" => $posts], JSON_UNESCAPED_UNICODE);

} catch (Throwable $e) {
    http_response_code(500);
    echo json_encode([
        "status" => "error",
        "message" => $e->getMessage()
    ], JSON_UNESCAPED_UNICODE);
}
