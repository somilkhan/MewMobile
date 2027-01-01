# cs_metadata_engineer chunks on the phone loop after the matrix: meta_set, meta_play2 on feature/cs3-addon-metadata 81f6828ca
for ch in meta_set meta_play2; do
  ( timeout 420 env bash -c "COMMIT=81f6828ca RUN=53191984909 DEV=phone CH=$ch; source /tmp/w/cmd/plib.sh; source /tmp/w/cmd/pass/$ch.sh; finish" > out_$ch.txt 2>&1; echo "EXIT=$?" >> out_$ch.txt )
  grep -h "^SUMMARY" out_$ch.txt | tail -1
done
