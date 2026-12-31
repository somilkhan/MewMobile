ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
pb all
tq "CineStream · CS3"; sleep 3; pb cinestream; s 20_grp_cinestream
tq "Bollyflix · CS3"; sleep 3; pb bollyflix; s 21_grp_bollyflix
tq "All"; sleep 3; tq "Filters"; sleep 3; s 22_filters_sheet; lst 40
