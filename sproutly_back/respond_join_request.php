<?php
error_reporting(E_ALL);
ini_set('display_errors', 1);
header('Content-Type: application/json; charset=utf-8');

$conn = new mysqli("localhost", "root", "", "sproutly_db");
$conn->set_charset("utf8mb4");

$data = json_decode(file_get_contents("php://input"), true);

$gardenId = intval($data["gardenId"] ?? 0);
$action = strtoupper(trim($data["action"] ?? ""));
$reviewerUserId = intval($data["reviewerUserId"] ?? 0);
$reason = trim($data["reason"] ?? "");

if ($gardenId <= 0 || $reviewerUserId <= 0 || !in_array($action, ["APPROVE", "REJECT"])) {
    http_response_code(400);
    echo json_encode(["status" => "error", "message" => "Dados inválidos"]);
    exit;
}

/* 🔎 buscar pedido pendente */
$stmt = $conn->prepare("
    SELECT id, requester_user_id
    FROM join_requests
    WHERE garden_id = ? AND status = 'PENDING'
    LIMIT 1
");
$stmt->bind_param("i", $gardenId);
$stmt->execute();
$res = $stmt->get_result();
$req = $res->fetch_assoc();
$stmt->close();

if (!$req) {
    echo json_encode(["status" => "error", "message" => "Pedido não encontrado"]);
    exit;
}

$requestId = $req["id"];
$requesterUserId = $req["requester_user_id"];

if ($action === "APPROVE") {

    /* atualizar pedido */
    $u = $conn->prepare("
        UPDATE join_requests
        SET status='APPROVED', reviewed_by=?, reviewed_at=NOW()
        WHERE id=?
    ");
    $u->bind_param("ii", $reviewerUserId, $requestId);
    $u->execute();
    $u->close();

    /* inserir membro */
    $m = $conn->prepare("
        INSERT IGNORE INTO garden_members (garden_id, user_id)
        VALUES (?, ?)
    ");
    $m->bind_param("ii", $gardenId, $requesterUserId);
    $m->execute();
    $m->close();

    echo json_encode(["status" => "success", "message" => "Pedido aceite"]);
    exit;
}

/* REJECT */
if ($reason === "") {
    echo json_encode(["status" => "error", "message" => "Motivo obrigatório"]);
    exit;
}

$r = $conn->prepare("
    UPDATE join_requests
    SET status='REJECTED', decision_reason=?, reviewed_by=?, reviewed_at=NOW()
    WHERE id=?
");
$r->bind_param("sii", $reason, $reviewerUserId, $requestId);
$r->execute();
$r->close();

echo json_encode(["status" => "success", "message" => "Pedido recusado"]);
