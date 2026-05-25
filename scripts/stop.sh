#!/bin/bash
# Description: Mock Serverコンテナを停止・削除する
# Usage: ./scripts/stop.sh

set -euo pipefail

CONTAINER_NAME="fictional-drug-and-disease-ref-mock-server"

echo "=== Mock Server 停止スクリプト ==="
echo ""

# Apple Container確認
if ! command -v container &> /dev/null; then
    echo "ERROR: Apple Containerがインストールされていません"
    exit 1
fi

# コンテナ停止・削除（実行中/停止済み問わず常にクリーンアップ）
echo "コンテナを停止・削除しています..."
container stop "$CONTAINER_NAME" 2>/dev/null || true
container delete "$CONTAINER_NAME" 2>/dev/null || true

echo ""
echo "=== 停止完了 ==="
echo "コンテナ '$CONTAINER_NAME' を停止・削除しました"
