# cs_metadata_engineer: one meta-only phone chunk on the phone loop, after this job's matrix chunks
( timeout 840 bash -c "COMMIT=8833c9700 RUN=53210682038 DEV=phone CH=meta_row; source /tmp/w/cmd/plib.sh; source /tmp/w/cmd/pass/meta_row.sh; finish" > out_meta_row.txt 2>&1; echo "EXIT=$?" >> out_meta_row.txt )
grep -h "^SUMMARY" out_meta_row.txt | tail -1
