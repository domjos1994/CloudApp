#!/bin/bash
# Save Second Password as env
export OC_PASS=johnDoe_1234

/var/www/html/occ app:install contacts
/var/www/html/occ app:install calendar
/var/www/html/occ app:install tasks
/var/www/html/occ app:install bookmarks
/var/www/html/occ app:install notes
/var/www/html/occ app:install spreed
/var/www/html/occ app:install polls
/var/www/html/occ app:install passwords
/var/www/html/occ user:add --display-name='John Doe' --password-from-env --group='users' jd
/var/www/html/occ config:system:set trusted_domains 1 --value='10.0.2.2'