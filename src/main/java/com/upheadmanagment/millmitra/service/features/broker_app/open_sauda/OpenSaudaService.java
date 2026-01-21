/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.open_sauda;

import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;

/**
 * OpenSauda
 *
 * @author SUNIT MAL
 * @since 21-01-26
 */
public class OpenSaudaService extends BrokerAppBaseService {

}

/*
Now make this feature OpenSauda for sales Sauda. with different table maintained.

3 products decides the price for all related products based on % sharing. (Bakery Maida, Chakki Atta, Bran) when the sauda is booked -->
The Sales sauda is created based on qty (20 tons) --> sauda is booked --> when the dispatch happens the customer may ask for 10Tons only,
and it can be mixed products (2 ton Suji, 3 ton Bran, 5 ton Bakery maida).

Outcome - When the sauda is booked, Then we to freeze the price for that day for 3 products --> Bran, Bakery Maida, Chakki atta.

The order should have an option should update the products while dispatch. The order is generated based on Qty (the product is unknown)

*/