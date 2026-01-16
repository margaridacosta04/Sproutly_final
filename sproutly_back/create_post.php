<?php
error_reporting(E_ALL);
ini_set('display_errors', 0);
ini_set('log_errors', 1);
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

header('Content-Type: application/json; charset=utf-8');

try {
    $conn = new mysqli("localhost", "root", "", "sproutly_db");
    $conn->set_charset("utf8mb4");

    $userId   = intval($_POST["userId"] ?? 0);
    $gardenId = intval($_POST["gardenId"] ?? 0);
    $caption  = trim($_POST["caption"] ?? "");

    if ($userId <= 0 || $gardenId <= 0) {
        http_response_code(400);
        echo json_encode([
            "status" => "error",
            "message" => "Dados em falta"
        ]);
        exit;
    }

    $imageUrl = null;

    if (isset($_FILES["photo"]) && $_FILES["photo"]["error"] === UPLOAD_ERR_OK) {
        $dir = __DIR__ . "/uploads/posts";
        if (!is_dir($dir)) mkdir($dir, 0777, true);

        $ext = pathinfo($_FILES["photo"]["name"], PATHINFO_EXTENSION) ?: "jpg";
        $file = "post_" . time() . "_" . rand(1000,9999) . "." . $ext;
        $path = "$dir/$file";

        if (!move_uploaded_file($_FILES["photo"]["tmp_name"], $path)) {
            throw new Exception("Erro a guardar imagem");
        }

        $imageUrl = "uploads/posts/$file";
    }

    $stmt = $conn->prepare("
        INSERT INTO posts (user_id, garden_id, caption, image_url, created_at)
        VALUES (?, ?, ?, ?, NOW())
    ");
    $stmt->bind_param("iiss", $userId, $gardenId, $caption, $imageUrl);
    $stmt->execute();

    echo json_encode([
        "status" => "success",
        "message" => "Post criado",
        "postId" => $conn->insert_id
    ]);
    exit;

} catch (Throwable $e) {
    http_response_code(500);
    echo json_encode([
        "status" => "error",
        "message" => $e->getMessage()
    ]);
    exit;
}
