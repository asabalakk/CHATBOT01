#!/data/data/com.termux/files/usr/bin/bash

LOCK_FILE="system_locked.flag"
MAIN_CLASS="ChatBot"

if [ -f "$LOCK_FILE" ]; then
    echo "HE THONG DANG BI KHOA DO CANH BAO BAO MAT!"
    exit 1
fi

javac *.java
java $MAIN_CLASS &
BOT_PID=$!
echo "Bot dang chay voi PID: $BOT_PID"

inotifywait -e modify,create,delete,move --exclude '(\.flag|\.txt|\.log|\.class|\.jpg|\.png)' . | while read path action file; do
    echo "PHAT HIEN THAY DOI TRAI PHEP: $file ($action)"
    echo "Phat hien thay doi file: $file ($action) luc $(date)" > $LOCK_FILE
    kill -15 $BOT_PID
    break
done

wait $BOT_PID
echo "He thong da tat an toan."
chmod +x watchdog.sh

